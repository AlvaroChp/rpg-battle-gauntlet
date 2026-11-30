package es.rpgbattlegauntlet.algorithm;

import es.rpgbattlegauntlet.config.CatalogoObjetos;
import es.rpgbattlegauntlet.enums.Calidad;
import es.rpgbattlegauntlet.enums.TipoEnemigo;
import es.rpgbattlegauntlet.model.Habilidad;
import es.rpgbattlegauntlet.model.Objeto;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.random.RandomGenerator;

import static es.rpgbattlegauntlet.enums.TipoEnemigo.*;

public final class GeneradorBotin {
    private record Entrada(String codigo, int peso, boolean enemigoUsaArma) {
        Entrada(String codigo, int peso) {
            this(codigo, peso, true);
        }
    }
    private record Tabla(int probabilidad, List<Entrada> entradas) {}

    private static final List<Entrada> ROBO_DRACONIANO = List.of(
            new Entrada("cimitarra_draconica", 30, false), new Entrada("ballesta", 30, false),
            new Entrada("botas_aladas", 40, false));
    private static final Map<TipoEnemigo, List<Entrada>> ROBO_ESPECIAL = Map.of(
            DRAGON, List.of(new Entrada("pergamino_requiem_dragon", 100, false)),
            DRACONIANO_CIMITARRA, ROBO_DRACONIANO,
            DRACONIANO_BALLESTA, ROBO_DRACONIANO,
            GUIVERNO, List.of(new Entrada("aguijon_riscos", 100, false)),
            DRAGON_ESCARCHA, List.of(new Entrada("pergamino_ventisca", 35, false),
                    new Entrada("cetro_invierno", 35, false), new Entrada("armadura_escarcha", 30, false)),
            DRAGON_OBSIDIANA, List.of(new Entrada("espada_obsidiana", 50, false),
                    new Entrada("armadura_obsidiana", 50, false)));
    private static final Map<TipoEnemigo, Tabla> TABLAS = Map.ofEntries(
            Map.entry(GOBLIN, new Tabla(35, List.of(new Entrada("daga_curva", 45),
                    new Entrada("capucha", 25), new Entrada("ligera", 20),
                    new Entrada("calzado_ligero", 10, false)))),
            Map.entry(GOBLIN_ARQUERO, new Tabla(40, List.of(new Entrada("arco_goblin", 75), new Entrada("daga_curva", 25, false)))),
            Map.entry(ESQUELETO, new Tabla(40, List.of(new Entrada("espada_antigua", 40), new Entrada("escudo_antiguo", 35), new Entrada("antigua", 25)))),
            Map.entry(CHAMAN, new Tabla(50, List.of(new Entrada("baston_chaman", 30),
                    new Entrada("tunica_chaman", 30), new Entrada("pergamino_proyectil", 40)))),
            Map.entry(OGRO, new Tabla(65, List.of(new Entrada("garrote", 50), new Entrada("pesada", 30),
                    new Entrada("botas_reforzadas", 10, false), new Entrada("botas_pesadas", 10, false)))),
            Map.entry(CABALLERO_OSCURO, new Tabla(75, List.of(new Entrada("espada_maldita", 40), new Entrada("oscura", 35), new Entrada("casco_oscuro", 25)))),
            Map.entry(NIGROMANTE, new Tabla(60, List.of(new Entrada("vara_osario", 35, false),
                    new Entrada("capucha_funeraria", 25), new Entrada("daga_ritual", 10, false), new Entrada("pocion_revitalizacion", 30)))),
            Map.entry(GOLEM_RUNICO, new Tabla(70, List.of(new Entrada("coraza_runica", 75),
                    new Entrada("pergamino_proteccion", 25)))),
            Map.entry(VERDUGO_ESPECTRAL, new Tabla(65, List.of(new Entrada("hacha_espectral", 40, false),
                    new Entrada("yelmo_espectral", 35), new Entrada("pergamino_cura_mayor", 25))))
    );

    private GeneradorBotin() {
    }

    public record BotinPosible(int probabilidad, List<Objeto> objetos, List<Objeto> armas,
                               boolean garantizado, List<Objeto> objetosCondicionales) {}

    private static List<String> codigosGarantizados(TipoEnemigo tipo) {
        return switch (tipo) {
            case DRACONIANO_CIMITARRA -> List.of("cimitarra_draconica");
            case DRACONIANO_BALLESTA -> List.of("ballesta");
            case GUIVERNO -> List.of("aguijon_riscos");
            case DRAGON_ESCARCHA, DRAGON_OBSIDIANA ->
                    ROBO_ESPECIAL.get(tipo).stream().map(Entrada::codigo).toList();
            default -> List.of();
        };
    }

    public static List<Objeto> alVencer(TipoEnemigo tipo, Set<String> robados, RandomGenerator azar) {
        var garantizados = codigosGarantizados(tipo);
        if (!garantizados.isEmpty()) {
            return garantizados.stream().filter(codigo -> !robados.contains(codigo))
                    .map(codigo -> crear(codigo, azar, 0)).toList();
        }
        return tirar(tipo, azar, robados).stream().toList();
    }

    public static BotinPosible consultar(TipoEnemigo tipo) {
        var garantizados = codigosGarantizados(tipo);
        if (!garantizados.isEmpty()) {
            return new BotinPosible(100, garantizados.stream().map(GeneradorBotin::objetoDeReferencia).toList(),
                    List.of(), true, List.of());
        }
        Tabla tabla = TABLAS.get(tipo);
        if (tabla == null) return new BotinPosible(0, List.of(), List.of(), false, List.of());
        var condicionales = tipo == CABALLERO_OSCURO
                ? List.of(objetoDeReferencia("pocion_revitalizacion")) : List.<Objeto>of();
        var objetos = new ArrayList<>(tabla.entradas().stream()
                .map(Entrada::codigo).map(GeneradorBotin::objetoDeReferencia).toList());
        objetos.addAll(condicionales);
        var armas = tabla.entradas().stream().filter(Entrada::enemigoUsaArma).map(Entrada::codigo)
                .filter(codigo -> CatalogoObjetos.habilidadArma(codigo).isPresent())
                .map(GeneradorBotin::objetoDeReferencia).toList();
        return new BotinPosible(tabla.probabilidad(), objetos, armas, false, condicionales);
    }

    private static Objeto objetoDeReferencia(String codigo) {
        if (CatalogoObjetos.codigosPergaminos().contains(codigo)) return CatalogoObjetos.pergamino(codigo);
        if (codigo.equals("pocion_revitalizacion")) return CatalogoObjetos.pocionRevitalizacion();
        if (codigo.equals("ballesta")) return CatalogoObjetos.equipo(codigo, Calidad.SUPERIOR, false);
        return CatalogoObjetos.equipo(codigo, Calidad.NORMAL, false);
    }

    public static List<Habilidad> habilidadesDeArmas(TipoEnemigo tipo) {
        Tabla tabla = TABLAS.get(tipo);
        if (tabla == null) return List.of();
        return tabla.entradas().stream().filter(Entrada::enemigoUsaArma).map(Entrada::codigo)
                .flatMap(codigo -> CatalogoObjetos.habilidadArma(codigo).stream()).toList();
    }

    public static Optional<Objeto> tirar(TipoEnemigo enemigo, RandomGenerator azar) {
        return tirar(enemigo, azar, Set.of());
    }

    private static Optional<Objeto> tirar(TipoEnemigo enemigo, RandomGenerator azar, Set<String> robados) {
        Tabla tabla = TABLAS.get(enemigo);
        if (tabla == null) return Optional.empty();
        var restantes = sinRobar(tabla.entradas(), robados);
        if (restantes.isEmpty() || azar.nextInt(100) >= tabla.probabilidad()) {
            return Optional.empty();
        }
        return Optional.of(elegirObjeto(restantes, azar, 0));
    }

    public static boolean quedanObjetosParaRobar(TipoEnemigo tipo, Set<String> robados) {
        return entradasRobo(tipo).stream().anyMatch(entrada -> !robados.contains(entrada.codigo()));
    }

    public static Objeto elegirBotinRobado(TipoEnemigo tipo, RandomGenerator azar, int probabilidadRobo, Set<String> robados) {
        var restantes = sinRobar(entradasRobo(tipo), robados);
        if (restantes.isEmpty()) throw new IllegalArgumentException("Este enemigo ya no tiene objetos para robar");
        if (tipo == DRAGON) return CatalogoObjetos.requiemDelDragon();
        return elegirObjeto(restantes, azar, probabilidadRobo / 4);
    }

    private static List<Entrada> entradasRobo(TipoEnemigo tipo) {
        var especiales = ROBO_ESPECIAL.get(tipo);
        if (especiales != null) return especiales;
        var tabla = TABLAS.get(tipo);
        return tabla == null ? List.of() : tabla.entradas();
    }

    private static List<Entrada> sinRobar(List<Entrada> entradas, Set<String> robados) {
        return entradas.stream().filter(entrada -> !robados.contains(entrada.codigo())).toList();
    }

    private static Objeto elegirObjeto(List<Entrada> entradas, RandomGenerator azar, int bonoCalidad) {
        int tirada = azar.nextInt(entradas.stream().mapToInt(Entrada::peso).sum());
        for (Entrada entrada : entradas) {
            if (tirada < entrada.peso()) {
                return crear(entrada.codigo(), azar, bonoCalidad);
            }
            tirada -= entrada.peso();
        }
        throw new IllegalStateException("La tirada de botín no corresponde a ninguna entrada");
    }

    private static Objeto crear(String codigo, RandomGenerator azar, int bonoCalidad) {
        return switch (codigo) {
            case "pergamino_proyectil", "pergamino_proteccion", "pergamino_cura_mayor", "pergamino_ventisca" -> CatalogoObjetos.pergamino(codigo);
            case "ballesta" -> CatalogoObjetos.equipo(codigo, Calidad.SUPERIOR, false);
            case "pocion_revitalizacion" -> CatalogoObjetos.pocionRevitalizacion();
            default -> CatalogoObjetos.equipo(codigo, Calidad.values()[tramo(azar.nextInt(100) + bonoCalidad)], false);
        };
    }

    private static int tramo(int tirada) {
        return tirada < 35 ? 0 : tirada < 85 ? 1 : 2;
    }
}
