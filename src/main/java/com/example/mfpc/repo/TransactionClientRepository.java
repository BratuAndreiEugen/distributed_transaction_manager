package com.example.mfpc.repo;

import com.example.mfpc.domain.Flight;
import com.example.mfpc.domain.Ticket;
import com.example.mfpc.repo.utils.*;
import com.example.mfpc.repo.utils.enums.LockType;
import com.example.mfpc.repo.utils.enums.TransactionStatus;
import com.example.mfpc.repo.utils.exceptions.BusinessRuleException;
import com.example.mfpc.repo.utils.exceptions.DeadlockVictimException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@Repository
public class TransactionClientRepository {
    private final JdbcTemplate db1;
    private final JdbcTemplate db2;
    private List<AppLevelTransaction> transactionList;
    private AtomicInteger lastTransactionId;
    private final List<AppLevelLock> locks;
    private final List<WaitForEntry> waitForGraph;
    private AtomicBoolean checkingForDeadlock;
    private final String MULTIPLE_ROWS = "00000000-0000-0000-0000-000000000000";

    public TransactionClientRepository(
            @Qualifier("jdbcTemplate1") JdbcTemplate db1,
            @Qualifier("jdbcTemplate2") JdbcTemplate db2) {
        this.db1 = db1;
        this.db2 = db2;
        this.transactionList = new CopyOnWriteArrayList<>();
        this.locks = new ArrayList<>();
        this.waitForGraph = new ArrayList<>();
        this.lastTransactionId  = new AtomicInteger(0);
        this.checkingForDeadlock = new AtomicBoolean(false);
    }

    private void wipeTransaction(Integer currentTransactionId){
        synchronized (locks) {
            locks.removeIf(lock -> lock.getTransactionId().equals(currentTransactionId));
        }
        synchronized (waitForGraph){
            waitForGraph.removeIf(entry -> entry.getOwningTransactionId().equals(currentTransactionId));
            for(WaitForEntry entry : waitForGraph)
            {
                entry.getWaitingTransactionIds().removeIf(id -> id.equals(currentTransactionId));
            }
        }
    }

    private List<List<Map<String, Object>>> dynamicallyExecuteTransaction(AppLevelTransaction transaction) {
        List<List<Map<String, Object>>> results = new ArrayList<>();
        for(SQLInstruction instruction : transaction.getInstructionList()){
            if (instruction.getRollbackString().equals("NONE")){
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

    private AppLevelLock tryReadLock(AppLevelTransaction transaction, String tableName, Integer counter){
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
                    wipeTransaction(transaction.getId());
                    throw new DeadlockVictimException("[" + transaction.getId() + "] The transaction has been selected as victim in a deadlock cycle and thus has been aborted");
                }
            }finally {
                checkingForDeadlock.set(false);
            }
        }

        synchronized (locks) {
            for (AppLevelLock lock : locks) {
                if(lock.getTransactionId().equals(transaction.getId())){
                    continue;
                }
                if (lock.getType() == LockType.WRITE && lock.getDbRecord().getTable().equals(tableName)) {
                    synchronized (waitForGraph) {
                        for (WaitForEntry entry : waitForGraph) {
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

    private AppLevelLock tryWriteLock(AppLevelTransaction transaction, String tableName, UUID resourceId, Integer counter){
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
                    wipeTransaction(transaction.getId());
                    throw new DeadlockVictimException("[" + transaction.getId() + "] The transaction has been selected as victim in a deadlock cycle and thus has been aborted");
                }
            } finally {
                checkingForDeadlock.set(false);
            }
        }

        synchronized (locks) {
            for (AppLevelLock lock : locks) {
                if(lock.getTransactionId().equals(transaction.getId())){
                    continue;
                }
                if ((lock.getDbRecord().getTable().equals(tableName) && lock.getType() == LockType.READ)
                        || (lock.getType() == LockType.WRITE && lock.getDbRecord().getTable().equals(tableName) && (lock.getDbRecord().getResourceId().equals(resourceId) || lock.getDbRecord().getResourceId().toString().equals(MULTIPLE_ROWS)))) {
                    synchronized (waitForGraph) {
                        for (WaitForEntry entry : waitForGraph) {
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

    public List<Flight> getAllFlights(Boolean sleepy) throws InterruptedException {
        Integer currentTransactionId = lastTransactionId.incrementAndGet();
        SQLInstruction instruction = SQLInstruction.builder()
                .instructionString("SELECT id, departure, destination, airline, departure_date, arrival_date, total_seats, available_seats, price FROM flights")
                .instructionParams(new ArrayList<>())
                .rollbackString("NONE")
                .tableName("flights")
                .executed(false)
                .dbClient(db1)
                .build();

        AppLevelTransaction transaction = new AppLevelTransaction(currentTransactionId, TransactionStatus.ACTIVE, new ArrayList<>(List.of(instruction)));
        transactionList.add(transaction);

        try {
            List<List<Map<String, Object>>> results = dynamicallyExecuteTransaction(transaction);
            if(sleepy)
                Thread.sleep(10000);
            transaction.commit();
            return results.get(0).stream().map(rs -> Flight.builder()
                    .id((UUID) rs.get("id"))
                    .departure((String) rs.get("departure"))
                    .destination((String) rs.get("destination"))
                    .airline((String) rs.get("airline"))
                    .departureDate(rs.get("departure_date").toString())
                    .arrivalDate(rs.get("arrival_date").toString())
                    .totalSeats((Integer) rs.get("total_seats"))
                    .availableSeats((Integer) rs.get("available_seats"))
                    .price((Integer) rs.get("price"))
                    .build()
            ).collect(Collectors.toList());
        } catch (Exception e){
            transaction.abort();
            e.printStackTrace();
            throw e;
        } finally {
            wipeTransaction(currentTransactionId);
        }

    }

    public void addFlight(Flight flight, Boolean sleepy) throws InterruptedException {
        Integer currentTransactionId = lastTransactionId.incrementAndGet();
        SQLInstruction instruction = SQLInstruction.builder()
                .instructionString("INSERT INTO flights (id, departure, destination, airline, departure_date, arrival_date, total_seats, available_seats, price) VALUES (?, ?, ?, ?, ?::TIMESTAMP, ?::TIMESTAMP, ?, ?, ?)")
                .instructionParams(new ArrayList<>(List.of(flight.getId(), flight.getDeparture(), flight.getDestination(), flight.getAirline(),
                        flight.getDepartureDate(), flight.getArrivalDate(), flight.getTotalSeats(), flight.getAvailableSeats(), flight.getPrice())))
                .rollbackString("DELETE FROM flights WHERE id = ?")
                .rollbackParams(new ArrayList<>(List.of(flight.getId())))
                .tableName("flights")
                .resourceId(flight.getId())
                .executed(false)
                .dbClient(db1)
                .build();

        AppLevelTransaction transaction = new AppLevelTransaction(currentTransactionId, TransactionStatus.ACTIVE, new ArrayList<>(List.of(instruction)));
        transactionList.add(transaction);

        try{
            List<List<Map<String, Object>>> results = dynamicallyExecuteTransaction(transaction);
            if(sleepy)
                Thread.sleep(10000);
            transaction.commit();
        }catch (Exception e){
            transaction.abort();
            e.printStackTrace();
            throw e;
        } finally {
            wipeTransaction(currentTransactionId);
        }
    }

    public void simpleBuyTicket(UUID userId, UUID flightId, Integer preferedSeat, Boolean sleepy) throws InterruptedException {
        Integer currentTransactionId = lastTransactionId.incrementAndGet();
        SQLInstruction instruction1 = SQLInstruction.builder()
                .instructionString("UPDATE flights SET available_seats = available_seats - 1 WHERE id = ?")
                .instructionParams(new ArrayList<>(List.of(flightId)))
                .rollbackString("UPDATE flights SET available_seats = available_seats + 1 WHERE id = ?")
                .rollbackParams(new ArrayList<>(List.of(flightId)))
                .tableName("flights")
                .resourceId(flightId)
                .executed(false)
                .dbClient(db1)
                .build();

        SQLInstruction instruction2 = SQLInstruction.builder()
                .instructionString("SELECT id, seat_number, user_id, flight_id FROM tickets WHERE flight_id = ? AND seat_number = ?")
                .instructionParams(new ArrayList<>(List.of(flightId, preferedSeat)))
                .rollbackString("NONE")
                .tableName("tickets")
                .executed(false)
                .dbClient(db1)
                .build();

        UUID newTicketId = UUID.randomUUID();
        SQLInstruction instruction3 = SQLInstruction.builder()
                .resourceId(newTicketId)
                .instructionString("INSERT INTO tickets (id, seat_number, user_id, flight_id) VALUES (?, ?, ?, ?)")
                .instructionParams(new ArrayList<>(List.of(newTicketId, preferedSeat, userId, flightId)))
                .rollbackString("DELETE FROM tickets WHERE id = ?")
                .rollbackParams(new ArrayList<>(List.of(newTicketId)))
                .tableName("tickets")
                .executed(false)
                .dbClient(db1)
                .build();



        AppLevelTransaction transaction = new AppLevelTransaction(currentTransactionId, TransactionStatus.ACTIVE, new ArrayList<>(List.of(instruction1, instruction2, instruction3)));
        transactionList.add(transaction);

        try {
            AppLevelLock lock1;
            Integer waitCounter = 0;
            do {
                waitCounter++;
                lock1 = tryWriteLock(transaction, instruction1.getTableName(), instruction1.getResourceId(), waitCounter);
            } while (lock1 == null);
            instruction1.getDbClient().update(instruction1.getInstructionString(), instruction1.getInstructionParams().toArray());
            instruction1.setExecuted(true);

            if(sleepy)
                Thread.sleep(10000);

            AppLevelLock lock2;
            waitCounter = 0;
            do {
                waitCounter++;
                lock2 = tryReadLock(transaction, instruction2.getTableName(), waitCounter);
            } while (lock2 == null);

            List<ResultSet> rs = instruction2.getDbClient().query(instruction2.getInstructionString(),
                    (rs1, rowNum) -> rs1,
                    instruction2.getInstructionParams().toArray());
            instruction2.setExecuted(true);
            if (!rs.isEmpty()) {
                throw new BusinessRuleException("Seat already taken");
            } else {
                AppLevelLock lock3;
                waitCounter = 0;
                do {
                    waitCounter++;
                    lock3 = tryWriteLock(transaction, instruction3.getTableName(), instruction3.getResourceId(), waitCounter);
                } while (lock3 == null);
                instruction3.getDbClient().update(instruction3.getInstructionString(), instruction3.getInstructionParams().toArray());
                instruction3.setExecuted(true);

            }
            transaction.commit();
        }catch (Exception e){
            transaction.abort();
            System.out.println(Arrays.toString(e.getStackTrace()));
            throw e;
        }finally {
            wipeTransaction(currentTransactionId);
        }

    }

    public void cancelFlight(UUID flightId, Boolean sleepy) throws SQLException, InterruptedException {
        Integer currentTransactionId = lastTransactionId.incrementAndGet();

        SQLInstruction instruction1 = SQLInstruction.builder()
                .instructionString("SELECT id, seat_number, user_id, flight_id FROM tickets WHERE flight_id = ?")
                .instructionParams(new ArrayList<>(List.of(flightId)))
                .rollbackString("NONE")
                .tableName("tickets")
                .executed(false)
                .dbClient(db1)
                .build();

        SQLInstruction repeatableInstruction2 = SQLInstruction.builder()
                .instructionString("DELETE FROM tickets WHERE flight_id = ?")
                .instructionParams(new ArrayList<>(List.of(flightId)))
                .rollbackString("TBD")
                .tableName("tickets")
                .resourceId(UUID.fromString(MULTIPLE_ROWS))
                .executed(false)
                .dbClient(db1)
                .build();

        SQLInstruction instruction3 = SQLInstruction.builder()
                .instructionString("SELECT id, departure, destination, airline, departure_date, arrival_date, total_seats, available_seats, price FROM flights WHERE id = ?")
                .instructionParams(new ArrayList<>(List.of(flightId)))
                .rollbackString("NONE")
                .tableName("flights")
                .executed(false)
                .dbClient(db1)
                .build();

        SQLInstruction instruction4 = SQLInstruction.builder()
                .instructionString("DELETE FROM flights WHERE id = ?")
                .instructionParams(new ArrayList<>(List.of(flightId)))
                .rollbackString("INSERT INTO flights (id, departure, destination, airline, departure_date, arrival_date, total_seats, available_seats, price) VALUES (?, ?, ?, ?, ?::TIMESTAMP, ?::TIMESTAMP, ?, ?, ?)")
                .tableName("flights")
                .resourceId(flightId)
                .executed(false)
                .dbClient(db1)
                .build();



        AppLevelTransaction transaction = new AppLevelTransaction(currentTransactionId, TransactionStatus.ACTIVE, new ArrayList<>(List.of(instruction1, repeatableInstruction2, instruction3, instruction4)));
        transactionList.add(transaction);

        try {
            AppLevelLock lock1;
            Integer waitCounter = 0;
            do {
                waitCounter++;
                lock1 = tryReadLock(transaction, instruction1.getTableName(), waitCounter);
            } while (lock1 == null);

            List<Ticket> tickets = instruction1.getDbClient().query(instruction1.getInstructionString(),
                    (rs1, rowNum) -> new Ticket(
                            UUID.fromString(rs1.getString("id")),
                            rs1.getInt("seat_number"),
                            UUID.fromString(rs1.getString("user_id")),
                            UUID.fromString(rs1.getString("flight_id"))
                    ),
                    instruction1.getInstructionParams().toArray());
            instruction1.setExecuted(true);

            String sql = "INSERT INTO tickets (id, seat_number, user_id, flight_id) VALUES";
            List<Object> params = new ArrayList<>();
            for(Ticket t: tickets){
                sql = sql.concat("(?, ?, ?, ?),");
                params.add(t.getId());
                params.add(t.getSeatNumber());
                params.add(t.getUserId());
                params.add(t.getFlightId());
            }
            sql = sql.substring(0, sql.length() - 1);
            repeatableInstruction2.setRollbackString(sql);
            repeatableInstruction2.setRollbackParams(params);

            AppLevelLock lock2;
            waitCounter = 0;
            do {
                waitCounter++;
                lock2 = tryWriteLock(transaction, repeatableInstruction2.getTableName(), repeatableInstruction2.getResourceId(), waitCounter);
            } while (lock2 == null);

            repeatableInstruction2.getDbClient().update(repeatableInstruction2.getInstructionString(), repeatableInstruction2.getInstructionParams().toArray());
            repeatableInstruction2.setExecuted(true);

            if(sleepy)
                Thread.sleep(10000);

            AppLevelLock lock3;
            waitCounter = 0;
            do {
                waitCounter++;
                lock3 = tryReadLock(transaction, instruction3.getTableName(), waitCounter);
            } while (lock3 == null);

            List<Flight> flights = instruction3.getDbClient().query(instruction3.getInstructionString(),
                    (rs, rowNum) -> new Flight(
                            rs.getObject("id", UUID.class),
                            rs.getString("departure"),
                            rs.getString("destination"),
                            rs.getString("airline"),
                            rs.getString("departure_date"),
                            rs.getString("arrival_date"),
                            rs.getInt("total_seats"),
                            rs.getInt("available_seats"),
                            rs.getInt("price")
                    ),
                    instruction3.getInstructionParams().toArray());
            instruction3.setExecuted(true);
            Flight flight = flights.getFirst();
            instruction4.setRollbackParams(List.of(flight.getId(), flight.getDeparture(), flight.getDestination(), flight.getAirline(), flight.getDepartureDate(), flight.getArrivalDate(), flight.getTotalSeats(), flight.getAvailableSeats(), flight.getPrice()));

            AppLevelLock lock4;
            waitCounter = 0;
            do {
                waitCounter++;
                lock4 = tryWriteLock(transaction, instruction4.getTableName(), instruction4.getResourceId(), waitCounter);
            }while(lock4 == null);

            instruction4.getDbClient().update(instruction4.getInstructionString(), instruction4.getInstructionParams().toArray());
            instruction4.setExecuted(true);

            transaction.commit();
        }catch (Exception e){
            transaction.abort();
            System.out.println(Arrays.toString(e.getStackTrace()));
            throw e;
        }finally {
            wipeTransaction(currentTransactionId);
        }



    }


}
