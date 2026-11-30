package es.rpgbattlegauntlet.enums;

public enum ClaseHeroe {
    GUERRERO,
    MAGO,
    ARQUERO,
    SANADOR,
    PICARO,
    FORASTERO;

    public boolean soloPruebas() {
        return this == FORASTERO;
    }
}
