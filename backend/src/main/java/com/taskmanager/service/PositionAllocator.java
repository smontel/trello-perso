package com.taskmanager.service;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.OptionalInt;

@Component
public class PositionAllocator {

    private static final int GAP = 1000;

    public OptionalInt calculerPosition(Integer precedente, Integer suivante) {
        if (precedente == null && suivante == null) {
            return OptionalInt.of(GAP);
        }
        if (precedente == null) {
            if (suivante > 1) {
                return OptionalInt.of(suivante / 2);
            }
            return OptionalInt.empty();
        }
        if (suivante == null) {
            return OptionalInt.of(precedente + GAP);
        }
        int milieu = precedente + (suivante - precedente) / 2;
        if (milieu <= precedente) {
            return OptionalInt.empty();
        }
        return OptionalInt.of(milieu);
    }

    public void renumeroter(List<Long> idsTries, PositionWriter writer) {
        int position = GAP;
        for (Long id : idsTries) {
            writer.write(id, position);
            position += GAP;
        }
    }

    @FunctionalInterface
    public interface PositionWriter {
        void write(Long id, int position);
    }
}
