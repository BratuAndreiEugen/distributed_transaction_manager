package com.example.mfpc.repo.utils;

import com.example.mfpc.repo.utils.enums.LockType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@AllArgsConstructor
@Getter
@Setter
@Builder
public class AppLevelLock {
    private LockType type;
    private DbRecord dbRecord;
    private Integer transactionId;
}
