package com.example.mfpc.repo;

import com.example.mfpc.repo.utils.*;
import com.example.mfpc.repo.utils.enums.LockType;
import com.example.mfpc.repo.utils.exceptions.DeadlockVictimException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;

@Repository
public class TransactionManager {
    private final JdbcTemplate db1;
    private final JdbcTemplate db2;
    private List<AppLevelTransaction> transactionList;

    private final List<AppLevelLock> locks;
    private final List<WaitForEntry> waitForGraph;
    private AtomicBoolean checkingForDeadlock;
    private final String MULTIPLE_ROWS = "00000000-0000-0000-0000-000000000000";

    public TransactionManager(
            @Qualifier("jdbcTemplate1") JdbcTemplate db1,
            @Qualifier("jdbcTemplate2") JdbcTemplate db2) {
        this.db1 = db1;
        this.db2 = db2;
        this.transactionList = new CopyOnWriteArrayList<>();
        this.locks = new ArrayList<>();
        this.waitForGraph = new ArrayList<>();
        this.checkingForDeadlock = new AtomicBoolean(false);
    }

    public void addTransaction(AppLevelTransaction transaction){
        transactionList.add(transaction);
    }

    public void wipeTransaction(AppLevelTransaction transaction){
        synchronized (locks) {
            locks.removeIf(lock -> lock.getTransactionId().equals(transaction.getId()));
        }
        synchronized (waitForGraph){
            waitForGraph.removeIf(entry -> entry.getOwningTransactionId().equals(transaction.getId()));
            for(WaitForEntry entry : waitForGraph)
            {
                entry.getWaitingTransactionIds().removeIf(id -> id.equals(transaction.getId()));
            }
        }
    }

    public List<List<Map<String, Object>>> dynamicallyExecuteTransaction(AppLevelTransaction transaction) {
        List<List<Map<String, Object>>> results = new ArrayList<>();
        for(SQLInstruction instruction : transaction.getInstructionList()){
            if (instruction.getRollbackString().equals("NONE") && instruction.getResourceId() == null){
                AppLevelLock lock;
                Integer waitCounter = 0;
                do {
                    waitCounter++;
                    lock = tryReadLock(transaction, instruction.getTableName(), waitCounter);
                } while(lock == null);

                List<Map<String, Object>> rows = instruction.getDbClient().queryForList(instruction.getInstructionString(),
                        instruction.getInstructionParams().toArray());

                instruction.setExecuted(true);
                results.add(rows);
            }
            else {
                AppLevelLock lock;
                Integer waitCounter = 0;
                do {
                    waitCounter++;
                    lock = tryWriteLock(transaction, instruction.getTableName(), instruction.getResourceId(),waitCounter);
                } while(lock == null);

                instruction.getDbClient().update(instruction.getInstructionString(), instruction.getInstructionParams().toArray());

                instruction.setExecuted(true);
            }
        }
        return results;
    }

    private boolean deadlockDetection(Integer startTransactionId, Integer currentTransactionId, Set<Integer> visited){
        if (visited.contains(currentTransactionId))
            return currentTransactionId.equals(startTransactionId);

        visited.add(currentTransactionId);

        for(WaitForEntry entry : waitForGraph){
            if(entry.getWaitingTransactionIds().contains(currentTransactionId)){
                if(deadlockDetection(startTransactionId, entry.getOwningTransactionId(), visited)){
                    return true;
                }
            }
        }
        return false;
    }

    private void checkForDeadlock(AppLevelTransaction transaction, Integer counter){
        if(counter > 20 && checkingForDeadlock.compareAndSet(false, true)){
            try {
                /// Deadlock Checker returns a list with the involved transactions, the victim will be the first
                Set<Integer> visited = new HashSet<>();
                boolean cycleDetected = false;

                synchronized (waitForGraph) {
                    cycleDetected = deadlockDetection(transaction.getId(), transaction.getId(), visited);
                }
                if (cycleDetected) {
                    /// Victim is current transaction
                    transaction.abort();
                    wipeTransaction(transaction);
                    throw new DeadlockVictimException("[" + transaction.getId() + "] The transaction has been selected as victim in a deadlock cycle and thus has been aborted");
                }
            }finally {
                checkingForDeadlock.set(false);
            }
        }
    }

    public AppLevelLock tryReadLock(AppLevelTransaction transaction, String tableName, Integer counter){
        checkForDeadlock(transaction, counter);

        synchronized (locks) {
            for (AppLevelLock lock : locks) {
                if(lock.getTransactionId().equals(transaction.getId())){
                    continue;
                }
                if (lock.getType() == LockType.WRITE && lock.getDbRecord().getTable().equals(tableName)) {
                    synchronized (waitForGraph) {
                        for (WaitForEntry entry : waitForGraph) {
                            if(entry.getOwningTransactionId().equals(transaction.getId()))
                                continue;

                            if(entry.getTable().equals(tableName) && entry.getRecordId() != null){ /// the owning transaction is writing
                                entry.getWaitingTransactionIds().add(transaction.getId());
                            }
                        }
                    }
                    return null;
                }
            }
            AppLevelLock newLock = new AppLevelLock(LockType.READ, DbRecord.builder().table(tableName).build(), transaction.getId());
            locks.add(newLock);
            synchronized (waitForGraph) {
                waitForGraph.add(new WaitForEntry(transaction.getId(), new HashSet<>(), tableName, null));
            }
            return newLock;
        }
    }

    public AppLevelLock tryWriteLock(AppLevelTransaction transaction, String tableName, UUID resourceId, Integer counter){
        checkForDeadlock(transaction, counter);

        synchronized (locks) {
            for (AppLevelLock lock : locks) {
                if(lock.getTransactionId().equals(transaction.getId())){
                    continue;
                }
                if ((lock.getDbRecord().getTable().equals(tableName) && lock.getType() == LockType.READ)
                        || (lock.getType() == LockType.WRITE && lock.getDbRecord().getTable().equals(tableName) && (lock.getDbRecord().getResourceId().equals(resourceId) || lock.getDbRecord().getResourceId().toString().equals(MULTIPLE_ROWS)))) {
                    synchronized (waitForGraph) {
                        for (WaitForEntry entry : waitForGraph) {
                            if(entry.getOwningTransactionId().equals(transaction.getId()))
                                continue;

                            if(entry.getRecordId() == null && entry.getTable().equals(tableName)){ /// the owning transaction is reading
                                entry.getWaitingTransactionIds().add(transaction.getId());
                            }
                            if(entry.getRecordId() != null && entry.getTable().equals(tableName) && (entry.getRecordId().equals(resourceId) || entry.getRecordId().toString().equals(MULTIPLE_ROWS))){ /// the owning transaction is writing
                                entry.getWaitingTransactionIds().add(transaction.getId());
                            }
                        }
                    }
                    return null;
                }
            }
            AppLevelLock newLock = new AppLevelLock(LockType.WRITE, DbRecord.builder().table(tableName).resourceId(resourceId).build(), transaction.getId());
            locks.add(newLock);
            synchronized (waitForGraph) {
                waitForGraph.add(new WaitForEntry(transaction.getId(), new HashSet<>(), tableName, resourceId));
            }
            return newLock;
        }
    }

    public void acquireLock(AppLevelTransaction transaction, SQLInstruction instruction){
        AppLevelLock lock;
        if(instruction.getRollbackString().equals("NONE") && instruction.getResourceId() == null) {
            Integer waitCounter = 0;
            do {
                waitCounter++;
                lock = tryReadLock(transaction, instruction.getTableName(), waitCounter);
            } while (lock == null);
        }
        else {
            Integer waitCounter = 0;
            do {
                waitCounter++;
                lock = tryWriteLock(transaction, instruction.getTableName(), instruction.getResourceId(), waitCounter);
            } while (lock == null);
        }
    }
}
