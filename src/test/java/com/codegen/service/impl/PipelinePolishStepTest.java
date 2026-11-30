package com.codegen.service.impl;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** V4.30 M2.3 补齐：polish_enums_refs 必须位于 scaffold 与 gen 之间。 */
class PipelinePolishStepTest {

    @Test
    @DisplayName("步骤顺序：scaffold → polish_enums_refs → gen")
    void polishStepSitsBetweenScaffoldAndGen() {
        List<String> keys = Arrays.asList(PipelineExecutor.STEP_KEYS);
        int scaffold = keys.indexOf("scaffold");
        int polish = keys.indexOf("polish_enums_refs");
        int gen = keys.indexOf("gen");
        assertTrue(scaffold >= 0 && polish >= 0 && gen >= 0, "步骤 key 必须存在");
        assertTrue(scaffold < polish, "polish_enums_refs 应在 scaffold 之后");
        assertTrue(polish < gen, "polish_enums_refs 应在 gen 之前");
    }
}
