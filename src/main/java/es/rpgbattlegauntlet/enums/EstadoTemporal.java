package es.rpgbattlegauntlet.enums;

public enum EstadoTemporal {
    DEFENSA(40, 0, 0),
    INTERCEPTANDO(0, 0, 0),
    BENDICION(25, 0, 0),
    EVASION(0, 50, 0),
    RALENTIZACION(0, 0, -4),
    ENVENENADO(0, 0, 0, 0, "veneno"),
    QUEMADO(0, 0, -4, 0, "quemadura"),
    ESCARCHA(0, 0, 0),
    CARGA_NUBE_PONZONOSA(0, 0, 0),
    CARGA_ALIENTO_GLACIAL(0, 0, 0),
    CARGA_DERRUMBE(0, 0, 0),
    CARGA_RUPTURA_VINCULO(0, 0, 0),
    CORAZA_AGRIETADA(0, 0, 0),
    VINCULO_ROTO(0, 0, 0),
    CARGA_FURIA_ANIMAL(0, 0, 0),
    CARGA_INCENDIO_CENIZA(0, 0, 0),
    CARGA_ONDA_RUNICA(0, 0, 0),
    MARCA_ESPECTRAL(0, 0, 0),
    GUARDIA_OSEA_ACTIVA(45, 0, 0),
    GUARDIA_OSCURA_ACTIVA(55, 0, 0),
    CONTRAATAQUE_LISTO(0, 0, 0),
    DEFENSA_DEBILITADA(0, 0, 0),
    PROTECCION_50(50, 0, 0),
    PURIFICADO(0, 0, 0);

    private final int reduccionDanio;
    private final int esquivaAdicional;
    private final int cambioVelocidad;
    private final int danioPeriodico;
    private final String eventoDanio;

    EstadoTemporal(int reduccionDanio, int esquivaAdicional, int cambioVelocidad) {
        this(reduccionDanio, esquivaAdicional, cambioVelocidad, 0, null);
    }

    EstadoTemporal(int reduccionDanio, int esquivaAdicional, int cambioVelocidad, int danioPeriodico, String eventoDanio) {
        this.reduccionDanio = reduccionDanio;
        this.esquivaAdicional = esquivaAdicional;
        this.cambioVelocidad = cambioVelocidad;
        this.danioPeriodico = danioPeriodico;
        this.eventoDanio = eventoDanio;
    }

    public int reduccionDanio() {
        return reduccionDanio;
    }

    public int esquivaAdicional() {
        return esquivaAdicional;
    }

    public int cambioVelocidad() {
        return cambioVelocidad;
    }

    public int danioPeriodico() {
        return danioPeriodico;
    }

    public boolean causaDanioPeriodico() {
        return eventoDanio != null;
    }

    public String eventoDanio() {
        return eventoDanio;
    }

    public boolean sePuedePurificar() {
        return this == ENVENENADO || this == QUEMADO || this == ESCARCHA;
    }
}
