package com.sam.evaluation.dto;

import java.util.List;

public record ReviewQueueView(List<ClassOption> classes, List<ApplicationView> applications) {

    public record ClassOption(Long id, String name) {
    }
}
