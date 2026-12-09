package es.rpgbattlegauntlet.model;

import es.rpgbattlegauntlet.algorithm.GeneradorBotin;
import es.rpgbattlegauntlet.config.CatalogoEncuentros;
import es.rpgbattlegauntlet.config.CatalogoEnemigos;
import es.rpgbattlegauntlet.config.CatalogoHeroes;
import es.rpgbattlegauntlet.config.CatalogoObjetos;
import es.rpgbattlegauntlet.config.Equilibrio;
import es.rpgbattlegauntlet.enums.Atributo;
import es.rpgbattlegauntlet.enums.Categoria;
import es.rpgbattlegauntlet.enums.RanuraEquipo;
import es.rpgbattlegauntlet.enums.ClaseHeroe;
import es.rpgbattlegauntlet.enums.Dificultad;
import es.rpgbattlegauntlet.enums.EstadoPartida;
import es.rpgbattlegauntlet.enums.TipoConsumible;
import es.rpgbattlegauntlet.enums.TipoEnemigo;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.random.RandomGenerator;

public final class Partida {

    private static final int TAMANO_EQUIPO = 3;
    private static final int PRIMER_ASEDIO_CON_ATRIBUTOS_COMPLETOS = 5;
    private static final List<String> CODIGO_KONAMI = List.of(
            "ArrowUp", "ArrowUp", "ArrowDown", "ArrowDown", "ArrowLeft", "ArrowRight", "ArrowLeft", "ArrowRight", "b", "a");

    private final UUID id = UUID.randomUUID();
    private final RandomGenerator azar;
    private final Map<UUID, Objeto> inventario = new LinkedHashMap<>();
    private final Map<UUID, Objeto> botin = new LinkedHashMap<>();
    private final Tienda tienda = new Tienda();
    private final List<EventoCombate> historialAnterior = new ArrayList<>();
    private Recompensa recompensa;
    private int oro;
    private int ronda;
    private List<Heroe> equipo = List.of();
    private Combate combate;
    private Dificultad dificultad = Dificultad.FACIL;
    private boolean reinoDraconico;
    private boolean devoradorDeReyes;
    private boolean gabrielDesbloqueado;
    private final Map<Heroe, EstadisticasBase> atributosAntesDelAsedio = new LinkedHashMap<>();

    public Partida() {
        this(RandomGenerator.getDefault());
    }

    public Partida(RandomGenerator azar) {
        this.azar = Objects.requireNonNull(azar, "La fuente de azar es obligatoria");
    }

    public UUID getId() {
        return id;
    }

    public static Partida iniciarDevoradorDeReyes() {
        return iniciarDevoradorDeReyes(RandomGenerator.getDefault());
    }

    static Partida iniciarDevoradorDeReyes(RandomGenerator azar) {
        var partida = new Partida(azar);
        var clases = new ArrayList<>(List.of(ClaseHeroe.values()));
        clases.removeIf(ClaseHeroe::esSecreta);
        java.util.Collections.shuffle(clases, partida.azar);
        partida.seleccionarHeroes(clases.subList(0, TAMANO_EQUIPO));
        partida.devoradorDeReyes = true;
        partida.ronda = 1;
        partida.abrirAsedio(1);
        return partida;
    }

    public boolean esDevoradorDeReyes() {
        return devoradorDeReyes;
    }

    private Combate abrirAsedio(int turno) {
        if (ronda < PRIMER_ASEDIO_CON_ATRIBUTOS_COMPLETOS) {
            for (Heroe heroe : equipo) {
                var base = heroe.getEstadisticasBase();
                atributosAntesDelAsedio.put(heroe, base);
                int pv = Math.max(1, atributoDeAsedio(base.pvMaximos()));
                heroe.recibirDanio(heroe.getPvActuales() - pv);
                heroe.cambiarEstadisticas(new EstadisticasBase(pv, base.pmMaximos(), atributoDeAsedio(base.fuerza()),
                        atributoDeAsedio(base.defensa()), atributoDeAsedio(base.inteligencia()),
                        atributoDeAsedio(base.resistencia()), base.velocidad(), base.critico(), base.esquiva(), base.destreza()));
            }
        }
        combate = Combate.asedio(equipo, CatalogoEnemigos.crear(TipoEnemigo.DRAGON, Dificultad.FACIL), azar, turno);
        return combate;
    }

    private int atributoDeAsedio(int atributo) {
        return atributo * ronda / PRIMER_ASEDIO_CON_ATRIBUTOS_COMPLETOS;
    }

    public synchronized EstadoPartida getEstado() {
        if (combate == null) {
            return ronda == 0 ? EstadoPartida.SELECCION_PERSONAJES : EstadoPartida.CAMPAMENTO_INICIAL;
        }
        if (devoradorDeReyes) {
            return switch (combate.getResultado()) {
                case EN_CURSO -> EstadoPartida.COMBATE;
                case GANADO -> EstadoPartida.DERROTA;
                case PERDIDO -> EstadoPartida.ENTRE_COMBATES;
            };
        }
        return switch (combate.getResultado()) {
            case EN_CURSO -> EstadoPartida.COMBATE;
            case GANADO -> ronda == getTotalRondas()
                    ? EstadoPartida.VICTORIA : EstadoPartida.ENTRE_COMBATES;
            case PERDIDO -> EstadoPartida.DERROTA;
        };
    }

    public synchronized int getRonda() {
        return ronda;
    }

    public synchronized int getTotalRondas() {
        if (devoradorDeReyes) return 0;
        return reinoDraconico ? CatalogoEncuentros.totalRondasReinoDraconico() : CatalogoEncuentros.totalRondas(dificultad);
    }

    public synchronized Combate getCombate() {
        return combate;
    }

    public synchronized Dificultad getDificultad() {
        return dificultad;
    }

    public synchronized Combate iniciarCombate() {
        return iniciarCombate(Dificultad.FACIL);
    }

    public synchronized Combate iniciarCombate(Dificultad modo) {
        return iniciarCombate(modo, 1);
    }

    public synchronized Combate iniciarCombate(Dificultad modo, int rondaInicial) {
        prepararCampamento(modo, rondaInicial);
        return iniciarDesdeCampamento();
    }

    public synchronized void prepararCampamento(Dificultad modo, int rondaInicial) {
        if (getEstado() != EstadoPartida.SELECCION_PERSONAJES || equipo.size() != TAMANO_EQUIPO) {
            throw new IllegalStateException("Solo puedes iniciar el combate con un equipo completo en selección");
        }
        Objects.requireNonNull(modo);
        validarClasesSecretas(modo, equipo.stream().map(Heroe::getClase).toList());
        if (rondaInicial < 1 || rondaInicial > CatalogoEncuentros.totalRondasReinoDraconico()
                || rondaInicial != 1 && modo != Dificultad.PRUEBAS) {
            throw new IllegalArgumentException("Solo puedes elegir un combate inicial del 1 al 20 en modo Pruebas");
        }
        dificultad = modo;
        reinoDraconico = rondaInicial > CatalogoEncuentros.RONDA_AZRATH;
        ronda = rondaInicial;
        oro = 100;
        for (Heroe heroe : equipo) {
            Objeto regalo = CatalogoObjetos.regaloInicial(heroe.getClase());
            inventario.put(regalo.id(), regalo);
        }
    }

    private Combate iniciarDesdeCampamento() {
        if (ronda == CatalogoEncuentros.RONDA_AZRATH + 1) {
            return abrirCombateDeAzrathEnElReino(CatalogoEnemigos.crear(TipoEnemigo.DRAGON, dificultad), 1);
        }
        return abrirRonda(ronda, 1, dificultad);
    }

    public synchronized Combate avanzarRonda(int rondaCompletada) {
        if (devoradorDeReyes) {
            if (getEstado() != EstadoPartida.ENTRE_COMBATES || rondaCompletada != ronda) {
                throw new IllegalStateException("Azrath debe superar el asedio actual");
            }
            historialAnterior.addAll(combate.getHistorial());
            progresarAsediantes();
            ronda++;
            return abrirAsedio(combate.getTurno() + 1);
        }
        if (getEstado() == EstadoPartida.CAMPAMENTO_INICIAL && rondaCompletada == ronda) {
            return iniciarDesdeCampamento();
        }
        if (getEstado() != EstadoPartida.ENTRE_COMBATES || rondaCompletada != ronda) {
            throw new IllegalStateException("Solo puedes avanzar desde la ronda actual tras ganarla");
        }
        liquidarVictoria();
        botin.clear();
        historialAnterior.addAll(combate.getHistorial());
        return abrirRonda(ronda + 1, combate.getTurno() + 1, dificultad);
    }

    private Combate abrirRonda(int numero, int primerTurno, Dificultad modo) {
        var enemigos = reinoDraconico ? CatalogoEncuentros.crearEnemigosReinoDraconico(numero, modo)
                : CatalogoEncuentros.crearEnemigos(numero, modo);
        var siguienteCombate = new Combate(equipo, enemigos, azar, primerTurno, modo == Dificultad.PRUEBAS);
        combate = siguienteCombate;
        ronda = numero;
        return combate;
    }

    public synchronized List<EventoCombate> getHistorial() {
        var eventos = new ArrayList<>(historialAnterior);
        if (combate != null) {
            eventos.addAll(combate.getHistorial());
        }
        return List.copyOf(eventos);
    }

    public synchronized boolean tieneOroIlimitado() {
        return dificultad == Dificultad.PRUEBAS;
    }

    public synchronized int getOro() {
        return oro;
    }

    public synchronized List<Objeto> getInventario() {
        return List.copyOf(inventario.values());
    }

    public synchronized List<Objeto> getBotin() {
        return List.copyOf(botin.values());
    }

    public synchronized List<Oferta> getOfertas() {
        if (devoradorDeReyes) return List.of();
        boolean pruebasDirectasContraAzrath = dificultad == Dificultad.PRUEBAS
                && ronda == CatalogoEncuentros.RONDA_AZRATH && getEstado() == EstadoPartida.CAMPAMENTO_INICIAL;
        boolean ofrecerPergamino = pruebasDirectasContraAzrath
                || (dificultad.permiteRutaDraconica() && ronda == CatalogoEncuentros.RONDA_AZRATH - 1);
        return tienda.ofertas(tieneOroIlimitado(), reinoDraconico, ofrecerPergamino);
    }

    public synchronized Recompensa getRecompensa() {
        return getEstado() == EstadoPartida.ENTRE_COMBATES ? recompensa : null;
    }

    public synchronized void actuar(AccionCombate accion) {
        exigirEstado(EstadoPartida.COMBATE);
        Objeto robado = combate.ejecutar(accion);
        if (robado != null) inventario.put(robado.id(), robado);
        liquidarVictoria();
    }

    public synchronized void recoger(UUID idObjeto) {
        exigirEstado(EstadoPartida.ENTRE_COMBATES);
        Objeto objeto = botin.remove(idObjeto);
        if (objeto == null) {
            throw new IllegalArgumentException("Ese botín ya no está disponible");
        }
        inventario.put(idObjeto, objeto);
    }

    public synchronized void equipar(UUID idHeroe, UUID idObjeto) {
        equipar(idHeroe, idObjeto, null);
    }

    public synchronized void equipar(UUID idHeroe, UUID idObjeto, RanuraEquipo ranura) {
        exigirCampamento();
        Objeto objeto = objetoEnInventario(idObjeto);
        List<Objeto> retirados = heroe(idHeroe).equipar(objeto, dificultad == Dificultad.PRUEBAS, ranura);
        inventario.remove(idObjeto);
        retirados.forEach(pieza -> inventario.put(pieza.id(), pieza));
    }

    public synchronized void desequipar(UUID idHeroe, RanuraEquipo ranura) {
        exigirCampamento();
        if (ranura == null) {
            throw new IllegalArgumentException("Ranura de equipo inválida");
        }
        Objeto objeto = heroe(idHeroe).desequipar(ranura);
        inventario.put(objeto.id(), objeto);
    }

    public synchronized void comprar(String codigo, UUID unidad) {
        exigirCampamento();
        boolean oroIlimitado = tieneOroIlimitado();
        Objeto objeto = tienda.comprar(codigo, unidad, oro, oroIlimitado, getOfertas());
        if (!oroIlimitado) {
            oro -= unidad == null ? objeto.precioCatalogo() : objeto.precioRecompra();
        }
        inventario.put(objeto.id(), objeto);
    }

    public synchronized void vender(UUID idObjeto) {
        exigirCampamento();
        Objeto objeto = objetoEnInventario(idObjeto);
        if (objeto.isNoVendible()) throw new IllegalArgumentException("El equipo del Forastero no se puede vender");
        inventario.remove(idObjeto);
        if (!tieneOroIlimitado()) {
            oro += objeto.precioVenta();
        }
        tienda.recibir(objeto);
    }

    public synchronized void usarConsumible(int turno, UUID actor, UUID idObjeto, UUID objetivo) {
        EstadoPartida estado = getEstado();
        if (estado != EstadoPartida.COMBATE && estado != EstadoPartida.ENTRE_COMBATES && estado != EstadoPartida.CAMPAMENTO_INICIAL) {
            throw new IllegalStateException("No se pueden usar consumibles en este estado");
        }
        Objeto objeto = objetoEnInventario(idObjeto);
        var efecto = objeto.efecto();
        if (efecto == null) {
            throw new IllegalArgumentException("El objeto seleccionado no es un consumible");
        }
        if (estado == EstadoPartida.COMBATE) {
            boolean traslado = dificultad.permiteRutaDraconica() && ronda == CatalogoEncuentros.RONDA_AZRATH
                    && efecto.tipo() == TipoConsumible.ANIQUILAR_DRAGON;
            var azrath = combate.usarConsumible(turno, actor, objeto, objetivo, traslado);
            if (azrath != null) entrarEnElReinoDraconico(azrath);
        } else {
            if (objeto.categoria() != Categoria.POCIONES) {
                throw new IllegalArgumentException("Entre combates solo se pueden usar pociones");
            }
            Heroe usuario = heroe(actor);
            Heroe destinatario = heroe(objetivo);
            if (!usuario.estaVivo()) {
                throw new IllegalArgumentException("Un héroe vivo debe administrar la poción");
            }
            if (efecto.tipo() == TipoConsumible.REVITALIZACION) {
                destinatario.revivir(efecto.cantidad());
            } else {
                if (!destinatario.estaVivo()) {
                    throw new IllegalArgumentException("La poción requiere un destinatario vivo");
                }
                efecto.validarRecuperacion(destinatario);
                destinatario.recibirCuracion(efecto.cantidad());
                destinatario.recuperarMagia(efecto.magia());
            }
        }
        inventario.remove(idObjeto);
        liquidarVictoria();
    }

    private void entrarEnElReinoDraconico(Enemigo azrath) {
        historialAnterior.addAll(combate.getHistorial());
        equipo.forEach(Combatiente::limpiarEstados);
        azrath.limpiarEstados();
        reinoDraconico = true;
        abrirCombateDeAzrathEnElReino(azrath, combate.getTurno() + 1);
    }

    private Combate abrirCombateDeAzrathEnElReino(Enemigo azrath, int primerTurno) {
        ronda = CatalogoEncuentros.RONDA_AZRATH + 1;
        var guardias = CatalogoEncuentros.crearEnemigosReinoDraconico(ronda, dificultad);
        combate = new Combate(equipo, List.of(azrath), azar, primerTurno, dificultad == Dificultad.PRUEBAS, guardias);
        return combate;
    }

    public synchronized void invertir(UUID idHeroe, Atributo atributo, int cantidad) {
        exigirEstado(EstadoPartida.ENTRE_COMBATES);
        heroe(idHeroe).invertir(atributo, cantidad);
    }

    private void liquidarVictoria() {
        if (getEstado() != EstadoPartida.ENTRE_COMBATES || (recompensa != null && recompensa.ronda() == ronda)) {
            return;
        }
        if (devoradorDeReyes) {
            atributosAntesDelAsedio.forEach(Heroe::cambiarEstadisticas);
            atributosAntesDelAsedio.clear();
            int experiencia = Equilibrio.experienciaRonda(ronda);
            int monedas = Equilibrio.oroRonda(ronda, combate.getCantidadTurnos(), 0, 0);
            recompensa = new Recompensa(ronda, monedas, experiencia, combate.getCantidadTurnos(), 0, 0);
            oro += monedas;
            equipo.forEach(heroe -> heroe.ganarExperiencia(experiencia));
            return;
        }
        var supervivientes = equipo.stream().filter(Heroe::estaVivo).toList();
        int turnos = combate.getCantidadTurnos();
        int consumibles = combate.getConsumiblesUsados();
        int experiencia = Equilibrio.experienciaRonda(ronda);
        int monedas = tieneOroIlimitado() ? 0 : Equilibrio.oroRonda(ronda, turnos, supervivientes.size(), consumibles);
        recompensa = new Recompensa(ronda, monedas, experiencia, turnos, supervivientes.size(), consumibles);
        tienda.registrarVictoria();
        oro += monedas;
        supervivientes.forEach(heroe -> heroe.ganarExperiencia(experiencia));
        for (Combatiente enemigo : combate.getEnemigos()) {
            var enemigoReal = (Enemigo) enemigo;
            var tipo = enemigoReal.getTipo();
            tienda.desbloquearArmas(tipo);
            GeneradorBotin.alVencer(tipo, combate.objetosRobados(enemigo.getId()), azar)
                    .forEach(objeto -> botin.put(objeto.id(), objeto));
            if (tipo == TipoEnemigo.CABALLERO_OSCURO && enemigoReal.tienePocionRevitalizacion()) {
                var pocion = enemigoReal.retirarPocionRevitalizacion();
                botin.put(pocion.id(), pocion);
            }
        }
    }

    private void progresarAsediantes() {
        var ofertas = tienda.ofertas(false, false, false);
        for (Heroe heroe : equipo) {
            var clase = heroe.getClase();
            boolean usaMagia = clase == ClaseHeroe.MAGO || clase == ClaseHeroe.SANADOR;
            Atributo ataque = usaMagia ? Atributo.INT : Atributo.FUE;
            while (heroe.getPuntos() > 0) {
                Atributo atributo = switch (heroe.getPuntos() % 3) {
                    case 1 -> Atributo.PV;
                    case 2 -> Atributo.RES;
                    default -> ataque;
                };
                heroe.invertir(atributo, 1);
            }
            Objeto mejora = null;
            int mejorDiferencia = 0;
            for (Oferta oferta : ofertas) {
                Objeto pieza = oferta.objeto();
                if (pieza.ranura() == null || oferta.precio() > oro || !pieza.cumpleRequisitos(heroe)) continue;
                Objeto arma = heroe.getEquipo().get(RanuraEquipo.ARMAS);
                if (pieza.ranura() == RanuraEquipo.ESCUDO
                        && (arma.dosManos() || heroe.getEquipo().containsKey(RanuraEquipo.DAGA_SECUNDARIA))) continue;
                if (pieza.ranura() == RanuraEquipo.ARMAS && (pieza.dosManos() && heroe.getEquipo().containsKey(RanuraEquipo.ESCUDO)
                        || heroe.getEquipo().containsKey(RanuraEquipo.DAGA_SECUNDARIA)
                        && pieza.familiaArma() != es.rpgbattlegauntlet.enums.FamiliaArma.DAGA)) continue;
                var equipada = heroe.getEquipo().get(pieza.ranura());
                int diferencia = valorParaAsedio(pieza, usaMagia) - valorParaAsedio(equipada, usaMagia);
                if (diferencia > mejorDiferencia) {
                    mejora = pieza;
                    mejorDiferencia = diferencia;
                }
            }
            if (mejora != null) {
                var piezaComprada = tienda.comprar(mejora.codigo(), null, oro, false, ofertas);
                oro -= mejora.precioCatalogo();
                heroe.equipar(piezaComprada);
            }
            heroe.revivir(100);
            heroe.recuperarMagia(heroe.getEstadisticasBase().pmMaximos());
        }
    }

    private static int valorParaAsedio(Objeto objeto, boolean usaMagia) {
        if (objeto == null) return 0;
        var bonos = objeto.bonificaciones();
        int ataque = usaMagia ? 2 * bonos.inteligencia() + bonos.potenciaMagica() : 2 * bonos.fuerza() + bonos.critico();
        return ataque + bonos.defensa() + 2 * bonos.resistencia() + bonos.velocidad() + bonos.esquiva();
    }

    private Heroe heroe(UUID idHeroe) {
        return equipo.stream().filter(heroe -> heroe.getId().equals(idHeroe)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("El héroe no existe"));
    }

    private Objeto objetoEnInventario(UUID idObjeto) {
        Objeto objeto = inventario.get(idObjeto);
        if (objeto == null) {
            throw new IllegalArgumentException("El objeto no está en el inventario");
        }
        return objeto;
    }

    private void exigirEstado(EstadoPartida esperado) {
        if (getEstado() != esperado) {
            throw new IllegalStateException("La acción necesita el estado " + esperado);
        }
    }

    private void exigirCampamento() {
        if (getEstado() != EstadoPartida.CAMPAMENTO_INICIAL) exigirEstado(EstadoPartida.ENTRE_COMBATES);
    }

    public synchronized List<Heroe> getEquipo() {
        return equipo;
    }

    public boolean isGabrielDesbloqueado() {
        return gabrielDesbloqueado;
    }

    public synchronized void desbloquearGabriel(List<String> teclas) {
        if (getEstado() != EstadoPartida.SELECCION_PERSONAJES) {
            throw new IllegalStateException("Solo puedes desbloquear a Gabriel durante la selección de héroes");
        }
        if (!CODIGO_KONAMI.equals(teclas)) {
            throw new IllegalArgumentException("Código Konami incorrecto");
        }
        gabrielDesbloqueado = true;
    }

    private void validarClasesSecretas(Dificultad modo, List<ClaseHeroe> clases) {
        if (modo != Dificultad.PRUEBAS && !gabrielDesbloqueado && clases.stream().anyMatch(ClaseHeroe::esSecreta)) {
            throw new IllegalArgumentException("Gabriel requiere el código Konami fuera de Pruebas");
        }
    }

    public synchronized void seleccionarHeroes(List<ClaseHeroe> clases) {
        seleccionarHeroes(clases, Dificultad.FACIL);
    }

    public synchronized void seleccionarHeroes(List<ClaseHeroe> clases, Dificultad modo) {
        if (getEstado() != EstadoPartida.SELECCION_PERSONAJES) {
            throw new IllegalStateException("La selección ya ha terminado");
        }
        if (clases == null || clases.size() != TAMANO_EQUIPO) {
            throw new IllegalArgumentException("Debes seleccionar exactamente tres héroes");
        }

        var clasesDistintas = new HashSet<>(clases);
        if (clasesDistintas.contains(null) || clasesDistintas.size() != TAMANO_EQUIPO) {
            throw new IllegalArgumentException("Debes seleccionar tres clases diferentes");
        }
        validarClasesSecretas(modo, clases);

        if (equipo.stream().map(Heroe::getClase).toList().equals(clases)) {
            return;
        }

        equipo = clases.stream().map(CatalogoHeroes::crearHeroe).toList();
        for (Heroe heroe : equipo) {
            for (Objeto objeto : CatalogoObjetos.inicial(heroe.getClase())) {
                if (heroe.getClase() == ClaseHeroe.PICARO && objeto.ranura() == RanuraEquipo.ARMAS
                        && heroe.getEquipo().containsKey(RanuraEquipo.ARMAS)) {
                    heroe.equipar(objeto, false, RanuraEquipo.DAGA_SECUNDARIA);
                } else {
                    heroe.equipar(objeto);
                }
            }
        }
    }
}
