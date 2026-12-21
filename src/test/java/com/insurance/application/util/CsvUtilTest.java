package com.insurance.application.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CsvUtilTest {

    @Test
    void quotesCommasAndQuotes() {
        assertThat(CsvUtil.row("a,b", "say \"hi\"", 5)).isEqualTo("\"a,b\",\"say \"\"hi\"\"\",5\n");
    }

    @Test
    void neutralisesFormulaInjection() {
        assertThat(CsvUtil.row("=1+1", "+cmd", "-2", "@SUM(A1)")).isEqualTo("'=1+1,'+cmd,'-2,'@SUM(A1)\n");
    }

    @Test
    void nullBecomesEmpty() {
        assertThat(CsvUtil.row("x", null)).isEqualTo("x,\n");
    }
}
