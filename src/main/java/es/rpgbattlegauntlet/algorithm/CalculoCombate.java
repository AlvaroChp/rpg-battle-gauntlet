package es.rpgbattlegauntlet.algorithm;

import es.rpgbattlegauntlet.model.Bonificaciones;
import es.rpgbattlegauntlet.model.Combatiente;
import es.rpgbattlegauntlet.model.Enemigo;
import es.rpgbattlegauntlet.model.Habilidad;
import es.rpgbattlegauntlet.model.Heroe;
import es.rpgbattlegauntlet.config.Equilibrio;

import static es.rpgbattlegauntlet.config.CatalogoHabilidades.PULSO_DE_VARA;
import static es.rpgbattlegauntlet.enums.EstadoTemporal.ENVENENADO;
import static es.rpgbattlegauntlet.enums.EstadoTemporal.ESCARCHA;
import static es.rpgbattlegauntlet.enums.TipoEfecto.DANIO_FISICO;
import static es.rpgbattlegauntlet.enums.TipoEfecto.DANIO_MAGICO;
import static es.rpgbattlegauntlet.enums.EstadoTemporal.VINCULO_ROTO;
import static es.rpgbattlegauntlet.enums.EstadoTemporal.QUEMADO;
import static es.rpgbattlegauntlet.enums.TipoEnemigo.DRAGON_ESCARCHA;
import static es.rpgbattlegauntlet.enums.TipoEnemigo.GOLEM_RUNICO;
import static es.rpgbattlegauntlet.enums.TipoEnemigo.GUIVERNO;

public final class CalculoCombate {

    private CalculoCombate() {
    }

    public static int danio(Combatiente atacante, Combatiente objetivo, Habilidad habilidad, boolean critico) {
        return danio(atacante, objetivo, habilidad, critico, 0);
    }

    public static int danio(Combatiente atacante, Combatiente objetivo, Habilidad habilidad, boolean critico, int reduccionMinima) {
        return danio(atacante, objetivo, habilidad, critico, reduccionMinima, atacante.getBonificaciones(), 1.0);
    }

    public static int danio(Combatiente atacante, Combatiente objetivo, Habilidad habilidad, boolean critico,
                           int reduccionMinima, Bonificaciones bonos, double escala) {
        var origen = atacante.getEstadisticasBase();
        boolean magico = habilidad.efecto() == DANIO_MAGICO;
        int inteligencia = origen.inteligencia() + bonos.inteligencia();
        double potencia = magico ? inteligencia + bonos.potenciaMagica()
                : 2.0 * (origen.fuerza() + bonos.fuerza());
        if (PULSO_DE_VARA.equals(habilidad)) {
            potencia = inteligencia * (Equilibrio.POTENCIA_PULSO_DE_VARA / 100.0);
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
        multiplicador *= multiplicadorPasivas(atacante, objetivo, magico, habilidad.estado() == ESCARCHA);
        if (habilidad.estado() == QUEMADO) multiplicador *= multiplicadorFuego(objetivo);
        return aplicarMitigacion(bruto, mitigacion, critico, escala * multiplicador * vulnerabilidad(objetivo), reduccion);
    }

    public static int danioPergamino(Combatiente objetivo, int potencia) {
        return danioPergamino(objetivo, potencia, false);
    }

    public static int danioPergamino(Combatiente objetivo, int potencia, boolean incendiario) {
        return danioPergamino(null, objetivo, potencia, incendiario);
    }

    public static int danioPergamino(Combatiente atacante, Combatiente objetivo, int potencia, boolean incendiario) {
        return danioPergamino(atacante, objetivo, potencia, incendiario, false);
    }

    public static int danioPergamino(Combatiente atacante, Combatiente objetivo, int potencia,
                                     boolean incendiario, boolean escarcha) {
        double multiplicador = multiplicadorContraDragones(atacante, objetivo)
                * vulnerabilidad(objetivo) * (incendiario ? multiplicadorFuego(objetivo) : 1)
                * multiplicadorPasivas(atacante, objetivo, true, escarcha);
        return aplicarMitigacion(potencia, defensaContra(atacante, objetivo, true), false, multiplicador, objetivo.reduccionDanio(true));
    }

    private static double multiplicadorPasivas(Combatiente atacante, Combatiente objetivo,
                                                boolean magico, boolean escarcha) {
        double multiplicador = 1;
        if (objetivo instanceof Enemigo enemigo) {
            if (magico && enemigo.getTipo() == GOLEM_RUNICO) {
                multiplicador *= (100 - Equilibrio.REDUCCION_MAGIA_GOLEM_RUNICO) / 100.0;
            }
            if (escarcha && enemigo.getTipo() == DRAGON_ESCARCHA) {
                multiplicador *= (100 - Equilibrio.REDUCCION_HIELO_DRAGON_ESCARCHA) / 100.0;
            }
        }
        if (atacante instanceof Enemigo enemigo && enemigo.getTipo() == GUIVERNO
                && objetivo instanceof Heroe && objetivo.tieneEstado(ENVENENADO)) {
            multiplicador *= 1 + Equilibrio.BONO_DANIO_GUIVERNO_HEROE_ENVENENADO / 100.0;
        }
        return multiplicador;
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
        return (int) Math.round(danioPorcentajePv(objetivo, 2) * multiplicadorFuego(objetivo));
    }

    public static int danioVeneno(Combatiente objetivo, boolean agravado) {
        return danioPorcentajePv(objetivo, agravado ? 4 : 2);
    }

    private static int danioPorcentajePv(Combatiente objetivo, int porcentaje) {
        return Math.max(1, (int) (objetivo.getEstadisticasBase().pvMaximos() * (long) porcentaje / 100));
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
