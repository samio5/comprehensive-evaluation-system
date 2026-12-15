package com.sam.evaluation.common;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ResultTest {

    @Test
    void okWrapsData() {
        Result<String> result = Result.ok("hello");

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getMessage()).isEqualTo("ok");
        assertThat(result.getData()).isEqualTo("hello");
    }

    @Test
    void errorHasNoData() {
        Result<Void> result = Result.error(404, "Application not found");

        assertThat(result.getCode()).isEqualTo(404);
        assertThat(result.getMessage()).isEqualTo("Application not found");
        assertThat(result.getData()).isNull();
    }
}
