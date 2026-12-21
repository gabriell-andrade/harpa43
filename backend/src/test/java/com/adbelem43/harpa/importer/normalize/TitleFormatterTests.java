package com.adbelem43.harpa.importer.normalize;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TitleFormatterTests {

    @Test
    void titulosSimples() {
        var r = TitleFormatter.format("CRISTO CURA, SIM!");
        assertThat(r.title()).isEqualTo("Cristo Cura, Sim!");
        assertThat(r.doubts()).isEmpty();
    }

    @Test
    void palavrasPequenasNoMeioFicamMinusculas() {
        assertThat(TitleFormatter.format("SOBRE AS ONDAS DO MAR").title()).isEqualTo("Sobre as Ondas do Mar");
    }

    @Test
    void primeiraPalavraSempreMaiuscula() {
        assertThat(TitleFormatter.format("A CIDADE").title()).isEqualTo("A Cidade");
    }

    @Test
    void depoisDeDoisPontosMaiuscula() {
        var r = TitleFormatter.format("VEM: O SENHOR");
        assertThat(r.title()).isEqualTo("Vem: O Senhor");
        assertThat(r.doubts()).isNotEmpty();
    }

    @Test
    void hifenComPronomeObliquo() {
        var r = TitleFormatter.format("GUIA-ME, Ó DEUS");
        assertThat(r.title()).isEqualTo("Guia-me, Ó Deus");
        assertThat(r.doubts()).contains("tem hífen");
    }

    @Test
    void hifenComParteNormalCapitalizada() {
        assertThat(TitleFormatter.format("PAI-NOSSO").title()).isEqualTo("Pai-Nosso");
    }

    @Test
    void digitoViraDuvida() {
        var r = TitleFormatter.format("SALMO 121");
        assertThat(r.title()).isEqualTo("Salmo 121");
        assertThat(r.doubts()).contains("tem dígito");
    }

    @Test
    void aspasPreservadasEPalavraAposAbertura() {
        var r = TitleFormatter.format("\"EIS O REI\"");
        assertThat(r.title()).isEqualTo("\"Eis o Rei\"");
        assertThat(r.doubts()).contains("tem aspas");
        assertThat(TitleFormatter.format("DISSE \"O SENHOR\"").title()).isEqualTo("Disse \"O Senhor\"");
    }

    @Test
    void apostrofoDeixaOQueVemDepoisMinusculo() {
        var r = TitleFormatter.format("P'RA SEMPRE");
        assertThat(r.title()).isEqualTo("P'ra Sempre");
        assertThat(r.doubts()).contains("tem apóstrofo");
    }

    @Test
    void letraMinusculaNaFonteViraDuvida() {
        var r = TitleFormatter.format("CORAçÃO");
        assertThat(r.title()).isEqualTo("Coração");
        assertThat(r.doubts()).contains("tem letra minúscula na fonte");
    }

    @Test
    void palavraDeUmaLetraDiferenteDasPermitidasViraDuvida() {
        assertThat(TitleFormatter.format("CRISTO E A IGREJA").doubts()).isEmpty();
        assertThat(TitleFormatter.format("PLANO B DE DEUS").doubts()).hasSize(1);
    }

    @Test
    void espacosNormalizados() {
        assertThat(TitleFormatter.format("  CRISTO   VIVE ").title()).isEqualTo("Cristo Vive");
    }

    @Test
    void tituloVazioOuSoComEspacos() {
        assertThat(TitleFormatter.format("   ").title()).isEmpty();
        assertThat(TitleFormatter.format(null).title()).isEmpty();
        assertThat(TitleFormatter.format("   ").doubts()).isEmpty();
    }
}
