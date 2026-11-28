package es.rpgbattlegauntlet.algorithm;

import es.rpgbattlegauntlet.model.Combatiente;
import es.rpgbattlegauntlet.model.Enemigo;
import es.rpgbattlegauntlet.model.Habilidad;
import es.rpgbattlegauntlet.model.Heroe;

import static es.rpgbattlegauntlet.config.CatalogoHabilidades.PULSO_DE_VARA;
import static es.rpgbattlegauntlet.enums.TipoEfecto.DANIO_FISICO;
import static es.rpgbattlegauntlet.enums.TipoEfecto.DANIO_MAGICO;
import static es.rpgbattlegauntlet.enums.EstadoTemporal.VINCULO_ROTO;
import static es.rpgbattlegauntlet.enums.EstadoTemporal.QUEMADO;

public final class CalculoCombate {

    private CalculoCombate() {
    }

    public static int danio(Combatiente atacante, Combatiente objetivo, Habilidad habilidad, boolean critico) {
        return danio(atacante, objetivo, habilidad, critico, 0);
    }

    public static int danio(Combatiente atacante, Combatiente objetivo, Habilidad habilidad, boolean critico, int reduccionMinima) {
        var origen = atacante.getEstadisticasBase();
        var bonos = atacante.getBonificaciones();
        boolean magico = habilidad.efecto() == DANIO_MAGICO;
        int inteligencia = origen.inteligencia() + bonos.inteligencia();
        double potencia = magico ? inteligencia + bonos.potenciaMagica()
                : 2.0 * (origen.fuerza() + bonos.fuerza());
        if (PULSO_DE_VARA.equals(habilidad)) {
            potencia = inteligencia * 0.5;
        }
        double defensa = defensaContra(atacante, objetivo, magico);
        double mitigacion = defensa * (100 - habilidad.penetracion()) / 100.0;
        double bruto = potencia + habilidad.potencia();
        if (magico && atacante instanceof Heroe) {
            bruto = Math.min(64, bruto);
        }
        double multiplicador = atacante instanceof Enemigo enemigo ? enemigo.getMultiplicadorDanio() : 1.0;
        if (habilidad.efecto() == DANIO_FISICO) {
            double fraccionVidaPerdida = 1 - (double) atacante.getPvActuales() / origen.pvMaximos();
            multiplicador *= 1 + fraccionVidaPerdida * atacante.getBonoMaximoFuriaMaldita() / 100;
        }
        int reduccion = Math.max(objetivo.reduccionDanio(magico), reduccionMinima);
        multiplicador *= multiplicadorContraDragones(atacante, objetivo);
        if (habilidad.estado() == QUEMADO) multiplicador *= multiplicadorFuego(objetivo);
        return aplicarMitigacion(bruto, mitigacion, critico, multiplicador * vulnerabilidad(objetivo), reduccion);
    }

    public static int danioPergamino(Combatiente objetivo, int potencia) {
        return danioPergamino(objetivo, potencia, false);
    }

    public static int danioPergamino(Combatiente objetivo, int potencia, boolean incendiario) {
        return danioPergamino(null, objetivo, potencia, incendiario);
    }

    public static int danioPergamino(Combatiente atacante, Combatiente objetivo, int potencia, boolean incendiario) {
        double multiplicador = multiplicadorContraDragones(atacante, objetivo)
                * vulnerabilidad(objetivo) * (incendiario ? multiplicadorFuego(objetivo) : 1);
        return aplicarMitigacion(potencia, defensaContra(atacante, objetivo, true), false, multiplicador, objetivo.reduccionDanio(true));
    }

    private static double defensaContra(Combatiente atacante, Combatiente objetivo, boolean magico) {
        int defensa = magico ? objetivo.getResistenciaEfectiva() : objetivo.getDefensaEfectiva();
        int penetracion = atacante == null ? 0 : atacante.getPenetracionFiloFantasma();
        return defensa * (100 - penetracion) / 100.0;
    }

    private static double multiplicadorContraDragones(Combatiente atacante, Combatiente objetivo) {
        if (atacante instanceof Heroe heroe && objetivo instanceof Enemigo enemigo && enemigo.getTipo().esDragon()) {
            return 1 + heroe.getBonoDanioContraDragones() / 100.0;
        }
        return 1;
    }

    public static int danioQuemadura(Combatiente objetivo) {
        return (int) Math.round(QUEMADO.danioPeriodico() * multiplicadorFuego(objetivo));
    }

    public static int danioVeneno(Combatiente objetivo) {
        return Math.max(1, (int) (objetivo.getEstadisticasBase().pvMaximos() * 2L / 100));
    }

    private static double multiplicadorFuego(Combatiente objetivo) {
        return (100 - objetivo.getResistenciaFuego()) / 100.0;
    }

    private static double vulnerabilidad(Combatiente objetivo) {
        return objetivo.tieneEstado(VINCULO_ROTO) ? 1.25 : 1.0;
    }

    private static int aplicarMitigacion(double bruto, double mitigacion, boolean critico, double multiplicador, int reduccion) {
        double reducido = Math.max(bruto * 0.25, bruto - mitigacion);
        double multiplicadorCritico = critico ? 1.5 : 1.0;
        double finalTrasProteccion = reducido * multiplicadorCritico * (100 - reduccion) / 100.0;
        return Math.max(1, (int) Math.round(finalTrasProteccion * multiplicador));
    }

    public static int curacion(Combatiente atacante, Habilidad habilidad) {
        var bonos = atacante.getBonificaciones();
        return Math.min(89, habilidad.potencia() + 2 * (atacante.getEstadisticasBase().inteligencia()
                + bonos.inteligencia()) + bonos.potenciaMagica());
    }
}
