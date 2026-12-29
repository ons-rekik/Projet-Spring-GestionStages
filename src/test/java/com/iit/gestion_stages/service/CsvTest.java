package com.iit.gestion_stages.service;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CsvTest {

    @Test
    void celluleSimpleResteTelleQuelle() {
        assertThat(Csv.cellule("Khelifi")).isEqualTo("Khelifi");
        assertThat(Csv.cellule(null)).isEmpty();
    }

    @Test
    void celluleAvecSeparateurOuGuillemetsEstEntouree() {
        assertThat(Csv.cellule("a;b")).isEqualTo("\"a;b\"");
        assertThat(Csv.cellule("dit \"oui\"")).isEqualTo("\"dit \"\"oui\"\"\"");
    }

    @Test
    void uneFormuleExcelEstNeutralisee() {
        assertThat(Csv.cellule("=SOMME(A1:A2)")).isEqualTo("'=SOMME(A1:A2)");
        assertThat(Csv.cellule("@cmd")).isEqualTo("'@cmd");
    }

    @Test
    void decouperRespecteLesGuillemets() {
        List<String> cellules = Csv.decouper("Ben Salah;\"Omar; le grand\";\"a \"\"b\"\"\";", ';');

        assertThat(cellules).containsExactly("Ben Salah", "Omar; le grand", "a \"b\"", "");
    }
}
