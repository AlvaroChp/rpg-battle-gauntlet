package es.rpgbattlegauntlet.model;

import es.rpgbattlegauntlet.config.CatalogoHabilidades;
import es.rpgbattlegauntlet.config.Equilibrio;
import es.rpgbattlegauntlet.enums.Atributo;
import es.rpgbattlegauntlet.enums.ClaseHeroe;
import es.rpgbattlegauntlet.enums.EstadoTemporal;
import es.rpgbattlegauntlet.enums.FamiliaArma;
import es.rpgbattlegauntlet.enums.RanuraEquipo;
import es.rpgbattlegauntlet.enums.TipoEfecto;
import es.rpgbattlegauntlet.enums.TipoObjetivo;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class Heroe extends Combatiente {
    public static final String ESPECIAL_DAGAS_DOBLES = "especial_dagas_dobles";

    private final ClaseHeroe clase;
    private final Map<RanuraEquipo, Objeto> equipo = new EnumMap<>(RanuraEquipo.class);
    private int nivel = 1;
    private int experiencia;
    private int puntos;

    public Heroe(ClaseHeroe clase, EstadisticasBase estadisticasBase) {
        super(estadisticasBase);
        this.clase = Objects.requireNonNull(clase, "La clase del héroe es obligatoria");
    }

    public ClaseHeroe getClase() {
        return clase;
    }

    public Map<RanuraEquipo, Objeto> getEquipo() {
        return Map.copyOf(equipo);
    }

    @Override
    public int getResistenciaFuego() {
        Objeto armadura = equipo.get(RanuraEquipo.ARMADURAS);
        return armadura == null ? 0 : armadura.getResistenciaFuego();
    }

    int resistenciaEstados() {
        Objeto armadura = equipo.get(RanuraEquipo.ARMADURAS);
        return armadura == null ? 0 : armadura.getResistenciaEstados();
    }

    @Override
    void aplicarEstado(EstadoTemporal estado, int turnos) {
        Objeto armadura = equipo.get(RanuraEquipo.ARMADURAS);
        if (estado == EstadoTemporal.ESCARCHA && armadura != null && armadura.isInmuneEscarcha()) return;
        super.aplicarEstado(estado, turnos);
    }

    public int getNivel() {
        return nivel;
    }

    public int getExperiencia() {
        return experiencia;
    }

    public int getPuntos() {
        return puntos;
    }

    public int probabilidadRobo() {
        int bonoEquipo = equipo.values().stream().mapToInt(Objeto::getBonoRobo).sum();
        return Math.min(90, 20 + 2 * getEstadisticasBase().destreza() + bonoEquipo);
    }

    @Override
    public int getBonoMaximoFuriaMaldita() {
        Objeto arma = equipo.get(RanuraEquipo.ARMAS);
        return arma == null ? 0 : arma.getBonoMaximoFuriaMaldita();
    }

    @Override
    public int getPenetracionFiloFantasma() {
        Objeto arma = equipo.get(RanuraEquipo.ARMAS);
        return arma != null && arma.isFiloFantasma() ? 100 : 0;
    }

    @Override
    public int penetracionFiloFantasma(Habilidad habilidad) {
        int penetracion = getPenetracionFiloFantasma();
        return penetracion > 0 && (habilidad.id().equals(CatalogoHabilidades.ATAQUE_BASICO.id())
                || habilidad.id().equals(habilidadArma().id())) ? penetracion : 0;
    }

    public int getBonoDanioContraDragones() {
        Objeto arma = equipo.get(RanuraEquipo.ARMAS);
        Objeto secundaria = equipo.get(RanuraEquipo.DAGA_SECUNDARIA);
        return Math.max(arma == null ? 0 : arma.getBonoDanioContraDragones(),
                secundaria == null ? 0 : secundaria.getBonoDanioContraDragones());
    }

    @Override
    public Bonificaciones getBonificaciones() {
        return bonificacionesParaArma(equipo.get(RanuraEquipo.ARMAS));
    }

    Bonificaciones bonificacionesParaArma(Objeto arma) {
        return equipo.entrySet().stream()
                .filter(pieza -> pieza.getKey() != RanuraEquipo.ARMAS && pieza.getKey() != RanuraEquipo.DAGA_SECUNDARIA
                        || pieza.getValue() == arma)
                .map(pieza -> pieza.getValue().bonificaciones())
                .reduce(Bonificaciones.NINGUNA, Bonificaciones::sumar);
    }

    @Override
    int reduccionAlDefenderse() {
        return equipo.containsKey(RanuraEquipo.ESCUDO) ? Equilibrio.REDUCCION_ESCUDO : super.reduccionAlDefenderse();
    }

    @Override
    int reduccionMagicaAlDefenderse() {
        Objeto escudo = equipo.get(RanuraEquipo.ESCUDO);
        return switch (clase) {
            case MAGO, SANADOR -> super.reduccionAlDefenderse();
            case GUERRERO, PICARO -> escudo != null && escudo.codigo().equals("escudo_magico")
                    ? super.reduccionAlDefenderse() : 0;
            case ARQUERO, FORASTERO -> 0;
        };
    }

    List<Objeto> equipar(Objeto objeto) {
        return equipar(objeto, false);
    }

    List<Objeto> equipar(Objeto objeto, boolean ignorarAtributos) {
        return equipar(objeto, ignorarAtributos, null);
    }

    List<Objeto> equipar(Objeto objeto, boolean ignorarAtributos, RanuraEquipo destino) {
        RanuraEquipo ranura = objeto.ranura();
        if (ranura == null || !objeto.cumpleRequisitos(this, ignorarAtributos)) {
            throw new IllegalArgumentException("El héroe no cumple los requisitos del equipo");
        }
        if (destino == RanuraEquipo.DAGA_SECUNDARIA) {
            Objeto principal = equipo.get(RanuraEquipo.ARMAS);
            if (clase != ClaseHeroe.PICARO || objeto.familiaArma() != FamiliaArma.DAGA
                    || principal == null || principal.familiaArma() != FamiliaArma.DAGA) {
                throw new IllegalArgumentException("Solo el pícaro con una daga principal puede equipar una daga secundaria");
            }
            ranura = destino;
        } else if (destino != null && destino != ranura) {
            throw new IllegalArgumentException("El objeto no se puede equipar en esa ranura");
        }
        if (ranura == RanuraEquipo.ESCUDO) {
            Objeto arma = equipo.get(RanuraEquipo.ARMAS);
            if (arma == null || arma.dosManos()) {
                throw new IllegalArgumentException("El escudo requiere un arma de una mano");
            }
        }

        var retirados = new ArrayList<Objeto>(2);
        Objeto anterior = equipo.put(ranura, objeto);
        if (anterior != null) {
            retirados.add(anterior);
        }
        if (objeto.dosManos() || ranura == RanuraEquipo.DAGA_SECUNDARIA) {
            Objeto escudo = equipo.remove(RanuraEquipo.ESCUDO);
            if (escudo != null) {
                retirados.add(escudo);
            }
        }
        if (ranura == RanuraEquipo.ESCUDO || ranura == RanuraEquipo.ARMAS && objeto.familiaArma() != FamiliaArma.DAGA) {
            Objeto secundaria = equipo.remove(RanuraEquipo.DAGA_SECUNDARIA);
            if (secundaria != null) retirados.add(secundaria);
        }
        return retirados;
    }

    Objeto desequipar(RanuraEquipo ranura) {
        if (ranura == RanuraEquipo.ARMAS) {
            throw new IllegalArgumentException("El arma equipada solo se puede sustituir por otra compatible");
        }
        Objeto equipada = equipo.get(ranura);
        if (equipada != null && equipada.isFijo()) {
            throw new IllegalArgumentException("El uniforme de combate no se puede quitar");
        }
        Objeto objeto = equipo.remove(ranura);
        if (objeto == null) {
            throw new IllegalArgumentException("La ranura está vacía");
        }
        return objeto;
    }

    Habilidad habilidadArma() {
        Objeto arma = equipo.get(RanuraEquipo.ARMAS);
        Objeto secundaria = equipo.get(RanuraEquipo.DAGA_SECUNDARIA);
        if (secundaria != null) {
            Habilidad principal = arma.habilidad();
            Habilidad otra = secundaria.habilidad();
            return new Habilidad(ESPECIAL_DAGAS_DOBLES, "Especial doble",
                    principal.nombre() + " y " + otra.nombre() + " al " + Equilibrio.DANIO_POR_DAGA_DOBLE
                            + " % de daño por golpe. " + principal.descripcion()
                            + (principal.equals(otra) ? "" : " " + otra.descripcion()),
                    principal.costePm() + otra.costePm(), TipoObjetivo.ENEMIGO, TipoEfecto.DANIO_FISICO,
                    0, 0, 0, 0, null, 0, 2);
        }
        return arma == null ? null : arma.habilidad();
    }

    Habilidad ataqueBasico() {
        Objeto arma = equipo.get(RanuraEquipo.ARMAS);
        var familia = arma == null ? null : arma.familiaArma();
        var basico = CatalogoHabilidades.ATAQUE_BASICO;
        return switch (familia) {
            case null -> basico.conNombre("Golpe");
            case VARA -> CatalogoHabilidades.PULSO_DE_VARA;
            case DAGA -> equipo.containsKey(RanuraEquipo.DAGA_SECUNDARIA)
                    ? new Habilidad(basico.id(), "Puñalada doble", "Golpea una vez con cada daga al "
                            + Equilibrio.DANIO_POR_DAGA_DOBLE + " % de su daño físico.",
                            0, TipoObjetivo.ENEMIGO, TipoEfecto.DANIO_FISICO, 0, 0, 0, 0, null, 0, 2)
                    : basico.conNombre("Puñalada");
            case ESPADA -> basico.conNombre(arma.dosManos() ? "Mandoble" : "Espadazo");
            case ARCO, BALLESTA -> basico.conNombre("Disparo");
            case GARROTE -> basico.conNombre("Garrotazo");
            case HACHA -> basico.conNombre("Hachazo");
            case RIFLE, SABLE -> new Habilidad(basico.id(), familia == FamiliaArma.RIFLE ? "Disparo de luz" : "Tajo de luz",
                    "Ignora la DEF y la RES del enemigo. Se puede esquivar.",
                    0, TipoObjetivo.ENEMIGO, TipoEfecto.DANIO_FISICO, 0, 0, 0, 100, null, 0);
        };
    }

    void ganarExperiencia(int cantidad) {
        experiencia += cantidad;
        while (experiencia >= Equilibrio.experienciaSiguiente(nivel)) {
            experiencia -= Equilibrio.experienciaSiguiente(nivel);
            nivel++;
            puntos += Equilibrio.puntosAlSubir(nivel);
            if (estaVivo()) {
                recibirCuracion(Equilibrio.PV_AL_SUBIR);
                recuperarMagia(Equilibrio.PM_AL_SUBIR);
            }
        }
    }

    void invertir(Atributo atributo, int cantidad) {
        if (atributo == null || cantidad < 1 || cantidad > puntos) {
            throw new IllegalArgumentException("La asignación de puntos no es válida");
        }
        var base = getEstadisticasBase();
        cambiarEstadisticas(new EstadisticasBase(
                base.pvMaximos() + (atributo == Atributo.PV ? cantidad * Equilibrio.PV_POR_PUNTO : 0),
                base.pmMaximos() + (atributo == Atributo.PM ? cantidad * Equilibrio.PM_POR_PUNTO : 0),
                base.fuerza() + (atributo == Atributo.FUE ? cantidad : 0),
                base.defensa() + (atributo == Atributo.DEF ? cantidad : 0),
                base.inteligencia() + (atributo == Atributo.INT ? cantidad : 0),
                base.resistencia() + (atributo == Atributo.RES ? cantidad : 0),
                base.velocidad() + (atributo == Atributo.VEL ? cantidad : 0),
                base.critico(), base.esquiva(), base.destreza() + (atributo == Atributo.DES ? cantidad : 0)));
        if (estaVivo()) {
            if (atributo == Atributo.PV) {
                recibirCuracion(cantidad * Equilibrio.PV_POR_PUNTO);
            }
            if (atributo == Atributo.PM) {
                recuperarMagia(cantidad * Equilibrio.PM_POR_PUNTO);
            }
        }
        puntos -= cantidad;
    }
}
