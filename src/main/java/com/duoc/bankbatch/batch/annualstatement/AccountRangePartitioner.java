package com.duoc.bankbatch.batch.annualstatement;

import org.springframework.batch.core.partition.support.Partitioner;
import org.springframework.batch.item.ExecutionContext;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AccountRangePartitioner implements Partitioner {

    private final List<String> accountIds;

    public AccountRangePartitioner(List<String> accountIds) {
        this.accountIds = accountIds;
    }

    @Override
    public Map<String, ExecutionContext> partition(int gridSize) {
        Map<String, ExecutionContext> partitions = new HashMap<>();

        if (accountIds.isEmpty()) {
            return partitions;
        }

        int actualGridSize = Math.min(gridSize, accountIds.size());
        List<List<String>> buckets = new ArrayList<>();
        for (int i = 0; i < actualGridSize; i++) {
            buckets.add(new ArrayList<>());
        }

        for (int i = 0; i < accountIds.size(); i++) {
            buckets.get(i % actualGridSize).add(accountIds.get(i));
        }

        for (int i = 0; i < buckets.size(); i++) {
            ExecutionContext context = new ExecutionContext();
            context.put("accountIds", String.join(",", buckets.get(i)));
            partitions.put("partition" + i, context);
        }

        return partitions;
    }
}
