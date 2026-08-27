package com.duoc.bankbatch.common;

import org.springframework.batch.item.ExecutionContext;
import org.springframework.batch.item.ItemStreamException;
import org.springframework.batch.item.ItemStreamReader;

import java.util.Iterator;
import java.util.List;

public class SynchronizedListItemReader<T> implements ItemStreamReader<T> {

    private final Iterator<T> iterator;

    public SynchronizedListItemReader(List<T> items) {
        this.iterator = items.iterator();
    }

    @Override
    public synchronized T read() {
        if (iterator.hasNext()) {
            return iterator.next();
        }
        return null;
    }

    @Override
    public void open(ExecutionContext executionContext) throws ItemStreamException {
    }

    @Override
    public void update(ExecutionContext executionContext) throws ItemStreamException {
    }

    @Override
    public void close() throws ItemStreamException {
    }
}
