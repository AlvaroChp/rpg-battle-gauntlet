package es.rpgbattlegauntlet.model;

import es.rpgbattlegauntlet.config.CatalogoObjetos;
import es.rpgbattlegauntlet.config.Equilibrio;
import es.rpgbattlegauntlet.enums.EstadoTemporal;
import es.rpgbattlegauntlet.enums.TipoEnemigo;

import java.util.Objects;
import java.util.UUID;

import static es.rpgbattlegauntlet.enums.EstadoTemporal.ENVENENADO;
import static es.rpgbattlegauntlet.enums.EstadoTemporal.ESCARCHA;

public final class Enemigo extends Combatiente {

    private final TipoEnemigo tipo;
    private final double multiplicadorDanio;
    private Objeto pocionRevitalizacion;
    private int accionesRealizadas;
    private boolean ataqueUnicoIniciado;
    private boolean reanimacionUsada;
    private boolean primerGolpeReducido;
    private UUID objetivoMarcado;

    public Enemigo(TipoEnemigo tipo, EstadisticasBase estadisticasBase) {
        this(tipo, estadisticasBase, 1.0);
    }

    public Enemigo(TipoEnemigo tipo, EstadisticasBase estadisticasBase, double multiplicadorDanio) {
        super(estadisticasBase);
        this.tipo = Objects.requireNonNull(tipo);
        this.multiplicadorDanio = multiplicadorDanio;
        this.pocionRevitalizacion = tipo == TipoEnemigo.CABALLERO_OSCURO ? CatalogoObjetos.pocionRevitalizacion() : null;
    }

    public TipoEnemigo getTipo() {
        return tipo;
    }

    @Override
    public int getBonoMaximoFuriaMaldita() {
        return tipo == TipoEnemigo.CABALLERO_OSCURO ? Equilibrio.BONO_MAXIMO_FURIA_CABALLERO_OSCURO : 0;
    }

    @Override
    public int getPenetracionFiloFantasma() {
        return tipo == TipoEnemigo.VERDUGO_ESPECTRAL ? 50 : 0;
    }

    @Override
    public int getResistenciaFuego() {
        return tipo.inmuneAQuemadura() ? 50 : 0;
    }

    @Override
    void aplicarEstado(EstadoTemporal estado, int turnos) {
        if (estado == EstadoTemporal.QUEMADO && tipo.inmuneAQuemadura()) return;
        if (tipo == TipoEnemigo.DRAGON_ESCARCHA && estado == ESCARCHA) return;
        if (tipo == TipoEnemigo.ESQUELETO && estado == ENVENENADO) return;
        super.aplicarEstado(estado, turnos);
    }

    int reducirPrimerGolpeDirecto(int danio) {
        if (tipo != TipoEnemigo.OGRO || primerGolpeReducido || danio <= 0) return danio;
        primerGolpeReducido = true;
        return Math.max(1, (int) Math.round(danio
                * (100 - Equilibrio.REDUCCION_PRIMER_GOLPE_OGRO) / 100.0));
    }

    void reiniciarReduccionPrimerGolpe() {
        if (tipo == TipoEnemigo.OGRO) primerGolpeReducido = false;
    }

    public double getMultiplicadorDanio() {
        return multiplicadorDanio;
    }

    public int getAccionesRealizadas() {
        return accionesRealizadas;
    }

    public boolean haIniciadoAtaqueUnico() {
        return ataqueUnicoIniciado;
    }

    void iniciarAtaqueUnico() {
        ataqueUnicoIniciado = true;
    }

    public boolean haUsadoReanimacion() {
        return reanimacionUsada;
    }

    void registrarReanimacion() {
        reanimacionUsada = true;
    }

    public UUID getObjetivoMarcado() {
        return objetivoMarcado;
    }

    void marcarObjetivo(UUID objetivo) {
        objetivoMarcado = objetivo;
    }

    public boolean tienePocionRevitalizacion() {
        return pocionRevitalizacion != null;
    }

    Objeto retirarPocionRevitalizacion() {
        Objeto pocion = pocionRevitalizacion;
        pocionRevitalizacion = null;
        return pocion;
    }

    void registrarAccion() {
        accionesRealizadas++;
    }
}
