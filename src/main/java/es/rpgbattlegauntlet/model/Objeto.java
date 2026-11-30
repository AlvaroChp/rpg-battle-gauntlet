package es.rpgbattlegauntlet.model;

import es.rpgbattlegauntlet.config.Equilibrio;
import es.rpgbattlegauntlet.enums.Calidad;
import es.rpgbattlegauntlet.enums.Categoria;
import es.rpgbattlegauntlet.enums.ClaseHeroe;
import es.rpgbattlegauntlet.enums.FamiliaArma;
import es.rpgbattlegauntlet.enums.RanuraEquipo;

import java.util.List;
import java.util.UUID;

public record Objeto(UUID id, String codigo, String nombre, Categoria categoria, Calidad calidad,
                     boolean inicial, Bonificaciones bonificaciones,
                     int fuerzaMinima, int inteligenciaMinima, int precioCatalogo,
                     int precioVenta, int precioRecompra, Habilidad habilidad, FamiliaArma familiaArma, EfectoConsumible efecto,
                     RanuraEquipo ranura, boolean dosManos) {

    public Objeto nuevaUnidad(boolean inicial) {
        return new Objeto(UUID.randomUUID(), codigo, nombre, categoria, calidad, inicial, bonificaciones,
                fuerzaMinima, inteligenciaMinima, precioCatalogo, precioVenta, precioRecompra, habilidad, familiaArma, efecto, ranura, dosManos);
    }

    public int getBonoMaximoFuriaMaldita() {
        return "espada_maldita".equals(codigo) ? Equilibrio.BONO_MAXIMO_FURIA_MALDITA : 0;
    }

    public boolean isFiloFantasma() {
        return "hacha_espectral".equals(codigo);
    }

    public int getBonoDanioContraDragones() {
        return switch (codigo) {
            case "cimitarra_draconica" -> 30;
            case "espada_obsidiana", "ballesta_cazadragones", "vara_draconica", "aguijon_riscos", "daga_colmillo" -> 50;
            case "cetro_invierno" -> 75;
            default -> 0;
        };
    }

    public int getResistenciaFuego() {
        return "armadura_obsidiana".equals(codigo) ? 70 : 0;
    }

    public boolean isInmuneEscarcha() {
        return "armadura_escarcha".equals(codigo);
    }

    public int getBonoRobo() {
        return switch (codigo) {
            case "capucha_ladron", "tunica_ladron" -> bonificaciones.critico();
            default -> 0;
        };
    }

    public List<ClaseHeroe> getClasesCompatibles() {
        if (isFijo()) {
            return List.of(ClaseHeroe.FORASTERO);
        }
        if (ranura == RanuraEquipo.ESCUDO) {
            return List.of(ClaseHeroe.GUERRERO, ClaseHeroe.PICARO);
        }
        if (familiaArma == FamiliaArma.ESPADA && dosManos) {
            return List.of(ClaseHeroe.GUERRERO);
        }
        return familiaArma == null ? List.of() : familiaArma.clasesCompatibles();
    }

    public boolean isFijo() {
        return "mono_combate".equals(codigo);
    }

    public int getResistenciaEstados() {
        return isFijo() ? 50 : 0;
    }

    public boolean isNoVendible() {
        return isFijo() || familiaArma == FamiliaArma.RIFLE || familiaArma == FamiliaArma.SABLE;
    }

    public boolean cumpleRequisitos(Heroe heroe) {
        return cumpleRequisitos(heroe, false);
    }

    boolean cumpleRequisitos(Heroe heroe, boolean ignorarAtributos) {
        var base = heroe.getEstadisticasBase();
        var clases = getClasesCompatibles();
        return (heroe.getClase() != ClaseHeroe.FORASTERO || ranura == null || clases.contains(ClaseHeroe.FORASTERO))
                && (ignorarAtributos || base.fuerza() >= fuerzaMinima && base.inteligencia() >= inteligenciaMinima)
                && (clases.isEmpty() || clases.contains(heroe.getClase()));
    }
}
