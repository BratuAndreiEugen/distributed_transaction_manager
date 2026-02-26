package com.example.mfpc.repo.utils;

import com.example.mfpc.repo.utils.enums.TransactionStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

@AllArgsConstructor
@Getter
@Setter
@Builder
public class AppLevelTransaction {
    private Integer id;
    private TransactionStatus status;
    private List<SQLInstruction> instructionList;

    public AppLevelTransaction(TransactionStatus status, List<SQLInstruction> instructionList) {
        this.status = status;
        this.instructionList = instructionList;
    }

    public void abort(){
        if(this.status == TransactionStatus.ABORTED){
            return;
        }

        for(SQLInstruction instruction : this.instructionList)
        {
            if(!instruction.getRollbackString().equals("NONE") && instruction.getExecuted()){
                instruction.getDbClient().update(instruction.getRollbackString(), instruction.getRollbackParams().toArray());
            }
        }
        this.status = TransactionStatus.ABORTED;
    }

    public void commit(){
        this.status = TransactionStatus.COMMITTED;
    }

}
