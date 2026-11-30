package es.rpgbattlegauntlet.model;

import es.rpgbattlegauntlet.algorithm.CalculoCombate;

import es.rpgbattlegauntlet.algorithm.GeneradorBotin;
import es.rpgbattlegauntlet.config.CatalogoObjetos;
import es.rpgbattlegauntlet.config.CatalogoEnemigos;
import es.rpgbattlegauntlet.config.CatalogoHeroes;
import es.rpgbattlegauntlet.config.Equilibrio;
import es.rpgbattlegauntlet.enums.EstadoTemporal;
import es.rpgbattlegauntlet.enums.RanuraEquipo;
import es.rpgbattlegauntlet.enums.ClaseHeroe;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Set;
import java.util.Random;

import static es.rpgbattlegauntlet.enums.Atributo.FUE;
import static es.rpgbattlegauntlet.enums.Atributo.DES;
import static es.rpgbattlegauntlet.enums.Calidad.*;
import static es.rpgbattlegauntlet.enums.Categoria.*;
import static es.rpgbattlegauntlet.enums.ClaseHeroe.*;
import static es.rpgbattlegauntlet.enums.Dificultad.PRUEBAS;
import static es.rpgbattlegauntlet.enums.TipoEnemigo.*;
import static org.junit.jupiter.api.Assertions.*;

class ProgresionTest {

    @Test
    void laTiendaCompraElEquipoInicialPeroNoLoOfrece() {
        var partida = trasPrimerEncuentro();
        var guerrero = partida.getEquipo().getFirst();
        partida.desequipar(guerrero.getId(), RanuraEquipo.ARMADURAS);
        var armadura = objeto(partida, "pesada_basica");
        int oro = partida.getOro();

        partida.vender(armadura.id());
        assertEquals(oro + 50, partida.getOro());
        assertThrows(IllegalArgumentException.class, () -> partida.comprar(null, armadura.id()));
        assertThrows(IllegalArgumentException.class, () -> partida.comprar("pesada_basica", null));
        assertTrue(partida.getOfertas().stream().noneMatch(oferta -> CatalogoObjetos.esEquipoInicial(oferta.objeto().codigo())));
    }

    @Test
    void equipoInicialAplicaBonosYSoloLosAtributosBaseCumplenRequisitos() {
        var partida = trasPrimerEncuentro();
        var guerrero = partida.getEquipo().getFirst();
        var arquero = partida.getEquipo().get(1);
        var mago = partida.getEquipo().getLast();
        assertEquals(19, guerrero.getEstadisticasBase().fuerza() + guerrero.getBonificaciones().fuerza());
        assertEquals("escudo", guerrero.getEquipo().get(RanuraEquipo.ESCUDO).codigo());
        assertEquals("Botas pesadas básicas", guerrero.getEquipo().get(RanuraEquipo.BOTAS).nombre());
        assertFalse(guerrero.getEquipo().containsKey(RanuraEquipo.GUANTES));
        assertEquals(31, guerrero.getDefensaEfectiva());
        assertEquals(3, guerrero.getVelocidadEfectiva());
        assertEquals(5, mago.getBonificaciones().potenciaMagica());
        assertEquals("vara_kryptoi", mago.getEquipo().get(RanuraEquipo.ARMAS).codigo());
        assertEquals(5, arquero.getEquipo().get(RanuraEquipo.BOTAS).bonificaciones().esquiva());

        partida.comprar("arco_largo", null);
        var arco = objeto(partida, "arco_largo");
        assertThrows(IllegalArgumentException.class, () -> partida.equipar(arquero.getId(), arco.id()));
        assertEquals(arco, objeto(partida, "arco_largo"));
        assertThrows(IllegalArgumentException.class, () -> partida.invertir(arquero.getId(), FUE, 4));
        partida.invertir(arquero.getId(), FUE, 2);
        partida.equipar(arquero.getId(), arco.id());
        assertEquals(arco, arquero.getEquipo().get(RanuraEquipo.ARMAS));
        assertEquals(1, arquero.getPuntos());
        var inicial = objeto(partida, "arco_corto");
        int oro = partida.getOro();
        partida.vender(inicial.id());
        assertEquals(oro + inicial.precioVenta(), partida.getOro());
        assertFalse(partida.getInventario().contains(inicial));
        assertTrue(partida.getOfertas().stream().noneMatch(oferta -> oferta.objeto() == inicial));
        partida.desequipar(arquero.getId(), RanuraEquipo.ARMADURAS);
        var armaduraInicial = objeto(partida, "tunica_cazador");
        oro = partida.getOro();
        partida.vender(armaduraInicial.id());
        assertEquals(oro + armaduraInicial.precioVenta(), partida.getOro());
        assertFalse(partida.getInventario().contains(armaduraInicial));
        assertTrue(partida.getOfertas().stream().noneMatch(oferta -> oferta.objeto() == armaduraInicial));
        assertThrows(IllegalArgumentException.class, () -> partida.desequipar(arquero.getId(), RanuraEquipo.ARMAS));
        assertSame(arco, arquero.getEquipo().get(RanuraEquipo.ARMAS));
        assertEquals("flecha_de_alcance", arquero.habilidadArma().id());

    }

    @Test
    void familiasDeArmasRestringenLaClaseAunqueCumplaLosAtributos() {
        var stats = new EstadisticasBase(100, 100, 30, 15, 30, 15, 10, 5, 5);
        for (var clase : ClaseHeroe.values()) {
            var heroe = new Heroe(clase, stats);
            for (String codigo : List.of("espada_basica", "daga", "garrote")) {
                assertEquals(clase == GUERRERO || clase == PICARO,
                        CatalogoObjetos.equipo(codigo, NORMAL, false).cumpleRequisitos(heroe));
            }
            for (String codigo : List.of("arco_largo", "ballesta")) {
                assertEquals(clase == ARQUERO, CatalogoObjetos.equipo(codigo, NORMAL, false).cumpleRequisitos(heroe));
            }
            assertEquals(clase == MAGO || clase == SANADOR,
                    CatalogoObjetos.equipo("vara_avanzada", NORMAL, false).cumpleRequisitos(heroe));
        }
    }

    @Test
    void cadaArmaTieneSuPropioAtaqueYLoConservaEnTodasLasCalidades() {
        var codigos = java.util.stream.Stream.concat(
                CatalogoObjetos.tienda().stream().filter(objeto -> objeto.categoria() == ARMAS).map(Objeto::codigo),
                java.util.stream.Stream.of("espada_antigua", "espada_maldita", "baston_chaman", "arco_goblin")).toList();
        var habilidades = new java.util.HashSet<String>();
        for (String codigo : codigos) {
            var habilidad = CatalogoObjetos.equipo(codigo, NORMAL, false).habilidad();
            assertTrue(habilidades.add(habilidad.id()), codigo);
            assertEquals(habilidad, CatalogoObjetos.equipo(codigo, INFERIOR, false).habilidad());
            assertEquals(habilidad, CatalogoObjetos.equipo(codigo, SUPERIOR, false).habilidad());
        }
    }

    @Test
    void filoDeLaMaldicionInfligeDanioYDebilitaLaDefensa() {
        var guerrero = new Heroe(GUERRERO, new EstadisticasBase(150, 20, 20, 15, 3, 8, 6, 5, 5));
        guerrero.equipar(CatalogoObjetos.equipo("espada_maldita", SUPERIOR, false));
        var enemigo = new Combatiente(new EstadisticasBase(100, 0, 1, 15, 0, 0, 1, 0, 0));
        var combate = new Combate(List.of(guerrero), List.of(enemigo), azar());
        combate.ejecutar(new AccionCombate(combate.getTurno(), guerrero.getId(), "filo_maldicion", enemigo.getId()));
        assertEquals(75, combate.getHistorial().getFirst().danio());
        assertEquals(10, enemigo.getDefensaEfectiva());
        assertEquals(14, guerrero.getPmActuales());
    }

    @Test
    void corteAlTendonReduceLaVelocidadAlAcertar() {
        var picaro = new Heroe(PICARO, new EstadisticasBase(85, 25, 14, 6, 4, 7, 17, 20, 15, 25));
        picaro.equipar(CatalogoObjetos.equipo("daga_curva", NORMAL, false));
        var enemigo = new Combatiente(new EstadisticasBase(100, 0, 1, 0, 0, 0, 10, 0, 0));
        var combate = new Combate(List.of(picaro), List.of(enemigo), azar());
        combate.ejecutar(new AccionCombate(combate.getTurno(), picaro.getId(), "corte_al_tendon", enemigo.getId()));
        assertEquals(47, combate.getHistorial().getFirst().danio());
        assertEquals(6, enemigo.getVelocidadEfectiva());
        assertEquals(1, enemigo.getEstados().get(EstadoTemporal.RALENTIZACION));
        assertEquals(21, picaro.getPmActuales());
    }

    @Test
    void ecoDeLaTormentaDaniaYRalentizaSoloALosSupervivientes() {
        var mago = CatalogoHeroes.crearHeroe(MAGO);
        mago.equipar(CatalogoObjetos.equipo("baston_chaman", NORMAL, false));
        var rival = new Combatiente(new EstadisticasBase(100, 0, 1, 0, 0, 0, 8, 0, 100));
        var fragil = new Combatiente(new EstadisticasBase(12, 0, 1, 0, 0, 0, 7, 0, 100));
        var combate = new Combate(List.of(mago), List.of(rival, fragil), azar());

        combate.ejecutar(new AccionCombate(combate.getTurno(), mago.getId(), "eco_de_la_tormenta", null));

        assertEquals(List.of(37, 12), combate.getHistorial().stream().map(EventoCombate::danio).toList());
        assertEquals(4, rival.getVelocidadEfectiva());
        assertEquals(1, rival.getEstados().get(EstadoTemporal.RALENTIZACION));
        assertTrue(fragil.getEstados().isEmpty());
        assertEquals(91, mago.getPmActuales());
    }

    @Test
    void flechaEnvenenadaDaniaAlFinalDeLosDosTurnosDelObjetivo() {
        var arquera = CatalogoHeroes.crearHeroe(ARQUERO);
        arquera.equipar(CatalogoObjetos.equipo("arco_goblin", NORMAL, false));
        var rival = new Combatiente(new EstadisticasBase(100, 0, 1, 0, 0, 0, 8, 0, 0));
        var combate = new Combate(List.of(arquera), List.of(rival), azar(99, 99, 49));
        combate.ejecutar(new AccionCombate(combate.getTurno(), arquera.getId(), "flecha_envenenada", rival.getId()));
        assertEquals(60, rival.getPvActuales());
        assertEquals(2, rival.getEstados().get(EstadoTemporal.ENVENENADO));

        combate.ejecutar(new AccionCombate(combate.getTurno(), rival.getId(), "defender", null));
        assertEquals(58, rival.getPvActuales());
        assertEquals(1, rival.getEstados().get(EstadoTemporal.ENVENENADO));
        combate.ejecutar(new AccionCombate(combate.getTurno(), arquera.getId(), "defender", null));
        assertEquals(58, rival.getPvActuales());
        combate.ejecutar(new AccionCombate(combate.getTurno(), rival.getId(), "defender", null));
        assertEquals(56, rival.getPvActuales());
        assertFalse(rival.getEstados().containsKey(EstadoTemporal.ENVENENADO));
        assertEquals(List.of(2, 2), combate.getHistorial().stream().filter(e -> e.habilidad().equals("veneno")).map(EventoCombate::danio).toList());
    }

    @Test
    void robarFallaEnElLimiteYPermiteReintentarSinDuplicarElObjeto() {
        var picaro = CatalogoHeroes.crearHeroe(PICARO);
        var goblin = CatalogoEnemigos.crear(GOBLIN);
        var combate = new Combate(List.of(picaro), List.of(goblin), azar(60, 99, 99, 59, 0, 35));
        assertNull(combate.ejecutar(new AccionCombate(combate.getTurno(), picaro.getId(), "robar", goblin.getId())));
        assertTrue(combate.puedeSerRobado(goblin));
        var robado = combate.ejecutar(new AccionCombate(combate.getTurno(), picaro.getId(), "robar", goblin.getId()));
        assertEquals("daga_curva", robado.codigo());
        assertTrue(combate.puedeSerRobado(goblin));
        assertEquals(15, picaro.getPmActuales());
    }

    @Test
    void elPicaroPuedeAgotarElBotinDeUnEnemigoSinDuplicados() {
        var picaro = CatalogoHeroes.crearHeroe(PICARO);
        var goblin = CatalogoEnemigos.crear(GOBLIN);
        var combate = new Combate(List.of(picaro), List.of(goblin), new Random() {
            @Override
            public int nextInt(int limite) { return 0; }
        });
        for (String codigo : List.of("daga_curva", "capucha", "ligera", "calzado_ligero")) {
            assertTrue(combate.puedeSerRobado(goblin));
            assertEquals(codigo, combate.ejecutar(
                    new AccionCombate(combate.getTurno(), picaro.getId(), "robar", goblin.getId())).codigo());
        }

        assertFalse(combate.puedeSerRobado(goblin));
        assertThrows(IllegalArgumentException.class, () -> combate.ejecutar(
                new AccionCombate(combate.getTurno(), picaro.getId(), "robar", goblin.getId())));
        assertTrue(GeneradorBotin.alVencer(GOBLIN, combate.objetosRobados(goblin.getId()), azar()).isEmpty());
        assertEquals("capucha", GeneradorBotin.alVencer(GOBLIN, Set.of("daga_curva"), azar(0, 0, 35)).getFirst().codigo());
    }

    @Test
    void armaRobadaEntraEnInventarioYLaDestrezaSubeLaProbabilidadDeRobo() {
        var partida = new Partida(azar(64, 0, 70, 99, 99));
        partida.seleccionarHeroes(List.of(PICARO, ARQUERO, GUERRERO));
        var combate = partida.iniciarCombate(PRUEBAS);
        var goblin = combate.getEnemigos().getFirst();
        var picaro = partida.getEquipo().getFirst();
        partida.actuar(new AccionCombate(combate.getTurno(), picaro.getId(), "robar", goblin.getId()));
        assertSame(objeto(partida, "daga_curva"), partida.getHistorial().getFirst().objetoRobado());
        assertEquals(SUPERIOR, objeto(partida, "daga_curva").calidad());
        partida.actuar(new AccionCombate(combate.getTurno(), partida.getEquipo().get(1).getId(), "ataque_basico", goblin.getId()));
        assertTrue(partida.getBotin().isEmpty());
        partida.invertir(picaro.getId(), DES, 3);
        assertEquals(23, picaro.getEstadisticasBase().destreza());
        assertEquals(71, picaro.probabilidadRobo());
    }

    @Test
    void modoPruebasTieneOroIlimitadoDesdeElCampamentoInicial() {
        var partida = new Partida(azar());
        partida.seleccionarHeroes(List.of(GUERRERO, MAGO, ARQUERO));
        partida.prepararCampamento(PRUEBAS, 1);
        assertTrue(partida.tieneOroIlimitado());

        int oroInicial = partida.getOro();
        partida.comprar("espada_pesada", null);
        assertEquals("espada_pesada", partida.getInventario().getLast().codigo());
        assertEquals(oroInicial, partida.getOro());
    }

    @Test
    void modoPruebasTieneCatalogoIlimitadoYRecompraPorUnidad() {
        var partida = new Partida(azar());
        partida.seleccionarHeroes(List.of(ARQUERO, GUERRERO, MAGO));
        var combate = partida.iniciarCombate(PRUEBAS);
        var arquero = partida.getEquipo().getFirst();
        partida.actuar(new AccionCombate(combate.getTurno(), arquero.getId(), "ataque_basico",
                combate.getEnemigos().getFirst().getId()));

        assertTrue(partida.tieneOroIlimitado());
        assertEquals(100, partida.getOro());
        partida.comprar("vara_avanzada", null);
        partida.comprar("pergamino_meteorito", null);
        partida.comprar("pergamino_meteorito", null);
        var pergaminos = partida.getInventario().stream().filter(objeto -> objeto.codigo().equals("pergamino_meteorito")).toList();
        assertEquals(2, pergaminos.size());
        assertNotEquals(pergaminos.get(0).id(), pergaminos.get(1).id());
        var ofertaFija = partida.getOfertas().stream().filter(oferta -> oferta.objeto().codigo().equals("pergamino_meteorito"))
                .findFirst().orElseThrow();
        assertNull(ofertaFija.existencias());

        var pergamino = pergaminos.getFirst();
        partida.vender(pergamino.id());
        partida.comprar(null, pergamino.id());
        assertTrue(partida.getInventario().contains(pergamino));
        assertThrows(IllegalArgumentException.class, () -> partida.comprar(null, pergamino.id()));
        assertEquals(100, partida.getOro());
        assertFalse(trasPrimerEncuentro().tieneOroIlimitado());
    }

    @Test
    void recompraConservaIdentidadYElProyectilPuedeComprarseSinLimite() {
        var partida = trasPrimerEncuentro();
        partida.comprar("pergamino_proyectil", null);
        var pergamino = partida.getInventario().getLast();
        partida.comprar("pergamino_proyectil", null);
        assertNotEquals(pergamino.id(), partida.getInventario().getLast().id());

        partida.vender(pergamino.id());
        assertEquals(2, partida.getOfertas().stream().filter(oferta -> oferta.objeto().codigo().equals("pergamino_proyectil")).count());
        var segundaMano = partida.getOfertas().stream().filter(oferta -> pergamino.id().equals(oferta.objeto().id()))
                .findFirst().orElseThrow();
        assertEquals(pergamino.precioVenta() * 2, segundaMano.precio());
        partida.comprar(null, pergamino.id());
        assertSame(pergamino, partida.getInventario().getLast());
        assertThrows(IllegalArgumentException.class, () -> partida.comprar(null, pergamino.id()));
        partida.comprar("pergamino_proyectil", null);
    }

    @Test
    void laTiendaReponeUnaUnidadTrasLasVictoriasAcordadas() {
        var tienda = new Tienda();
        var reposicion = java.util.Map.of("pergamino_purificacion", 2, "pergamino_regresion", 3);
        reposicion.keySet().forEach(codigo -> tienda.comprar(codigo, null, 1000, false,
                tienda.ofertas(false, false, false)));
        tienda.comprar("pergamino_meteorito", null, 1000, false, tienda.ofertas(false, false, false));

        for (int victorias = 0; victorias <= 4; victorias++) {
            int acumuladas = victorias;
            var ofertas = tienda.ofertas(false, victorias > 0, false);
            reposicion.forEach((codigo, plazo) -> {
                var oferta = ofertas.stream().filter(o -> o.objeto().codigo().equals(codigo)).findFirst().orElseThrow();
                assertEquals(acumuladas < plazo ? 0 : 1, oferta.existencias());
                assertEquals(acumuladas < plazo ? plazo - acumuladas : null, oferta.victoriasParaReponer());
            });
            var meteorito = ofertas.stream().filter(o -> o.objeto().codigo().equals("pergamino_meteorito"))
                    .findFirst().orElseThrow();
            assertEquals(0, meteorito.existencias());
            assertNull(meteorito.victoriasParaReponer());
            tienda.registrarVictoria();
        }
    }

    @Test
    void pocionesIlimitadasConUnidadesIndependientesYConsumoEnCampamento() {
        var partida = trasPrimerEncuentro();
        var mago = partida.getEquipo().getLast();
        mago.recibirDanio(10);
        mago.consumirMagia(21);
        partida.comprar("pocion_azul", null);
        partida.comprar("pocion_azul", null);
        assertEquals(3, partida.getInventario().stream().filter(objeto -> objeto.codigo().equals("pocion_azul"))
                .map(Objeto::id).distinct().count());
        var primera = partida.getInventario().getLast();
        partida.usarConsumible(0, mago.getId(), primera.id(), mago.getId());
        assertEquals(75, mago.getPvActuales());
        assertEquals(100, mago.getPmActuales());
        assertEquals(2, partida.getInventario().stream().filter(objeto -> objeto.codigo().equals("pocion_azul")).count());
        assertThrows(IllegalArgumentException.class, () -> partida.usarConsumible(0, mago.getId(), primera.id(), mago.getId()));
        assertNull(partida.getOfertas().stream().filter(oferta -> oferta.objeto().codigo().equals("pocion_azul"))
                .findFirst().orElseThrow().existencias());
        assertThrows(IllegalArgumentException.class, () -> partida.comprar("vara_avanzada", null));
    }

    @Test
    void pergaminoPideInteligenciaBaseRespetaResistenciaYNoGastaPm() {
        var partida = trasPrimerEncuentro();
        var mago = partida.getEquipo().getLast();
        partida.comprar("pergamino_ventisca", null);
        var pergamino = objeto(partida, "pergamino_ventisca");
        var combate = partida.avanzarRonda(1);
        var primerActor = combate.getOrdenActuacion().getFirst();
        var enemigo = combate.getEnemigos().getFirst();

        assertThrows(IllegalArgumentException.class, () -> partida.usarConsumible(combate.getTurno(),
                primerActor.getId(), pergamino.id(), null));
        assertEquals(pergamino, objeto(partida, "pergamino_ventisca"));
        while (combate.getOrdenActuacion().getFirst() != mago) {
            partida.actuar(new AccionCombate(combate.getTurno(), combate.getOrdenActuacion().getFirst().getId(), "defender", null));
        }
        int turno = combate.getTurno();
        int magia = mago.getPmActuales();
        partida.usarConsumible(turno, mago.getId(), pergamino.id(), null);

        assertEquals(magia, mago.getPmActuales());
        assertEquals(4, enemigo.getPvActuales());
        assertEquals(1, combate.getConsumiblesUsados());
        assertTrue(combate.getTurno() > turno);
        assertFalse(partida.getInventario().contains(pergamino));
    }

    @Test
    void catalogoTieneCuatroApartadosYCuatroPociones() {
        var ofertas = new Tienda().ofertas(false, false, false);
        assertEquals(4, ofertas.stream().map(oferta -> oferta.objeto().categoria()).distinct().count());
        assertEquals(8, ofertas.stream().filter(oferta -> oferta.objeto().categoria() == ARMAS).count());
        var varaDeMago = ofertas.stream().map(oferta -> oferta.objeto())
                .filter(objeto -> objeto.codigo().equals("vara_mago")).findFirst().orElseThrow();
        assertEquals("Vara de mago", varaDeMago.nombre());
        assertEquals("pulso", varaDeMago.habilidad().id());
        assertEquals(11, ofertas.stream().filter(oferta -> oferta.objeto().categoria() == ARMADURAS).count());
        var botasAladas = ofertas.stream().filter(oferta -> oferta.objeto().codigo().equals("botas_aladas"))
                .findFirst().orElseThrow();
        assertEquals(280, botasAladas.precio());
        assertEquals(RanuraEquipo.BOTAS, botasAladas.objeto().ranura());
        assertEquals(2, botasAladas.objeto().bonificaciones().defensa());
        assertEquals(5, botasAladas.objeto().bonificaciones().velocidad());
        assertEquals(12, botasAladas.objeto().bonificaciones().esquiva());
        var botasReforzadas = ofertas.stream().map(oferta -> oferta.objeto())
                .filter(objeto -> objeto.codigo().equals("botas_reforzadas")).findFirst().orElseThrow();
        assertEquals(4, botasReforzadas.bonificaciones().defensa());
        assertEquals(4, ofertas.stream().filter(oferta -> oferta.objeto().categoria() == POCIONES).count());
        assertEquals(12, ofertas.stream().filter(oferta -> oferta.objeto().categoria() == PERGAMINOS).count());
        assertTrue(ofertas.stream().filter(oferta -> oferta.objeto().categoria() == PERGAMINOS)
                .filter(oferta -> !oferta.objeto().codigo().equals("pergamino_proyectil"))
                .allMatch(oferta -> Integer.valueOf(1).equals(oferta.existencias())));
    }

    @Test
    void revitalizacionEnCampamentoRequiereUnAliadoCaidoYConsumeUnaUnidad() {
        var partida = trasPrimerEncuentro();
        var vivo = partida.getEquipo().getFirst();
        var caido = partida.getEquipo().get(1);
        partida.comprar("pocion_revitalizacion", null);
        var pocion = objeto(partida, "pocion_revitalizacion");
        assertThrows(IllegalArgumentException.class,
                () -> partida.usarConsumible(0, vivo.getId(), pocion.id(), caido.getId()));
        assertSame(pocion, objeto(partida, "pocion_revitalizacion"));
        caido.recibirDanio(caido.getPvActuales());
        partida.usarConsumible(0, vivo.getId(), pocion.id(), caido.getId());
        assertEquals(25, caido.getPvActuales());
        assertFalse(partida.getInventario().contains(pocion));
    }

    @Test
    void revitalizacionEnCombateDevuelveAlHeroeAlSiguienteCiclo() {
        var mago = CatalogoHeroes.crearHeroe(MAGO);
        var guerrero = CatalogoHeroes.crearHeroe(GUERRERO);
        guerrero.recibirDanio(150);
        var rival = new Combatiente(new EstadisticasBase(100, 0, 1, 0, 0, 0, 1, 0, 0));
        var combate = new Combate(List.of(mago, guerrero), List.of(rival), azar());
        var pocion = CatalogoObjetos.tienda().stream().filter(item -> item.codigo().equals("pocion_revitalizacion"))
                .findFirst().orElseThrow().nuevaUnidad(false);
        combate.usarConsumible(combate.getTurno(), mago.getId(), pocion, guerrero.getId());
        assertEquals(37, guerrero.getPvActuales());
        assertEquals(List.of(rival), combate.getOrdenActuacion());
        combate.ejecutar(new AccionCombate(combate.getTurno(), rival.getId(), "defender", null));
        assertEquals(List.of(mago, guerrero, rival), combate.getOrdenActuacion());
    }

    @Test
    void azrathSoloMencionaAlInvocadorComoHermanoSiVaeltharEstaEnElGrupo() {
        for (var clase : List.of(MAGO, PICARO)) {
            var combate = new Combate(List.of(CatalogoHeroes.crearHeroe(clase)),
                    List.of(CatalogoEnemigos.crear(DRAGON)), azar());
            var dialogo = combate.getHistorial().getFirst();
            assertEquals("dialogo_inicio", dialogo.habilidad());
            assertEquals(clase == MAGO, dialogo.nombreHabilidad().contains("Era tu hermano, ¿verdad?"));
        }
    }

    @Test
    void requiemSeRobaAlDragonYLoDerrotaAunqueEsteIleso() {
        var dragon = CatalogoEnemigos.crear(DRAGON);
        var picaro = CatalogoHeroes.crearHeroe(PICARO);
        var mago = new Heroe(MAGO, new EstadisticasBase(75, 100, 4, 5, 22, 14, 16, 5, 5));
        var combate = new Combate(List.of(picaro, mago), List.of(dragon), azar(59));
        var requiem = combate.ejecutar(new AccionCombate(combate.getTurno(), picaro.getId(), "robar", dragon.getId()));
        assertEquals("pergamino_requiem_dragon", requiem.codigo());
        assertEquals(22, requiem.inteligenciaMinima());
        assertFalse(requiem.cumpleRequisitos(CatalogoHeroes.crearHeroe(MAGO)));
        assertFalse(combate.puedeSerRobado(dragon));
        assertTrue(GeneradorBotin.tirar(DRAGON, azar()).isEmpty());
        assertEquals(650, dragon.getPvActuales());
        combate.usarConsumible(combate.getTurno(), mago.getId(), requiem, dragon.getId());
        assertEquals(0, dragon.getPvActuales());
        var historial = combate.getHistorial();
        assertEquals(List.of("dialogo_inicio", "robar", "dialogo_robo", "dialogo_pergamino",
                        "Pergamino de Dragón", "dialogo_muerte"),
                historial.stream().map(EventoCombate::habilidad).toList());
        assertEquals(650, historial.get(historial.size() - 2).danio());
    }

    @Test
    void pocionEnCombateGastaUnaAccionYRegistraMagiaRecuperada() {
        var partida = trasPrimerEncuentro();
        var mago = partida.getEquipo().getLast();
        mago.consumirMagia(55);
        partida.comprar("pocion_verde", null);
        var pocion = objeto(partida, "pocion_verde");
        var combate = partida.avanzarRonda(1);
        int turno = combate.getTurno();
        var actor = combate.getOrdenActuacion().getFirst();

        partida.usarConsumible(turno, actor.getId(), pocion.id(), mago.getId());

        assertTrue(combate.getTurno() > turno);
        assertEquals(95, mago.getPmActuales());
        assertEquals(1, combate.getConsumiblesUsados());
        assertEquals(50, combate.getHistorial().getFirst().magiaRecuperada());
        assertFalse(partida.getInventario().contains(pocion));
    }

    @Test
    void pocionSinRecuperacionNoSaleDelInventarioNiConsumeTurno() {
        var partida = trasPrimerEncuentro();
        var mago = partida.getEquipo().getLast();
        partida.comprar("pocion_verde", null);
        var pocion = objeto(partida, "pocion_verde");

        assertThrows(IllegalArgumentException.class,
                () -> partida.usarConsumible(0, mago.getId(), pocion.id(), mago.getId()));
        assertTrue(partida.getInventario().contains(pocion));

        var combate = partida.avanzarRonda(1);
        int turno = combate.getTurno();
        var actor = combate.getOrdenActuacion().getFirst();
        assertThrows(IllegalArgumentException.class,
                () -> partida.usarConsumible(turno, actor.getId(), pocion.id(), mago.getId()));
        assertEquals(turno, combate.getTurno());
        assertTrue(partida.getInventario().contains(pocion));
    }

    @Test
    void proteccionDivinaReduceLaMitadDelDanioDuranteDosTurnos() {
        var mago = new Heroe(MAGO, new EstadisticasBase(75, 100, 4, 5, 21, 14, 9, 5, 5));
        var rival = new Combatiente(new EstadisticasBase(80, 0, 5, 4, 0, 2, 1, 0, 0));
        var combate = new Combate(List.of(mago), List.of(rival), azar());
        mago.recibirDanio(60);
        Objeto pergamino = CatalogoObjetos.pergamino("pergamino_proteccion");

        combate.usarConsumible(1, mago.getId(), pergamino, null);

        assertEquals(15, mago.getPvActuales());
        assertEquals(50, mago.getReduccionDanio());
        assertEquals(2, mago.getEstados().get(EstadoTemporal.PROTECCION_50));
        combate.ejecutar(new AccionCombate(2, rival.getId(), "defender", null));
        combate.ejecutar(new AccionCombate(3, mago.getId(), "defender", null));
        assertEquals(1, mago.getEstados().get(EstadoTemporal.PROTECCION_50));
        combate.ejecutar(new AccionCombate(4, rival.getId(), "defender", null));
        combate.ejecutar(new AccionCombate(5, mago.getId(), "defender", null));
        assertFalse(mago.getEstados().containsKey(EstadoTemporal.PROTECCION_50));
        var caducidad = combate.getHistorial().getLast().ajustesPrevios().getFirst();
        assertEquals(1, caducidad.estados().antes().get(EstadoTemporal.PROTECCION_50));
        assertFalse(caducidad.estados().despues().containsKey(EstadoTemporal.PROTECCION_50));
    }

    @Test
    void dagaRitualEsBotinDelNigromantePeroNoFormaParteDeSusAtaques() {
        var daga = GeneradorBotin.tirar(NIGROMANTE, azar(59, 60, 35)).orElseThrow();

        assertEquals("daga_ritual", daga.codigo());
        assertEquals("sangria_ritual", daga.habilidad().id());
        assertEquals(50, daga.habilidad().porcentajeRoboVida());
        assertEquals(List.of(GUERRERO, PICARO), daga.getClasesCompatibles());
        assertTrue(GeneradorBotin.habilidadesDeArmas(NIGROMANTE).stream()
                .noneMatch(habilidad -> habilidad.id().equals("sangria_ritual")));
        assertTrue(CatalogoObjetos.tienda().stream().noneMatch(objeto -> objeto.codigo().equals("daga_ritual")));
    }

    @Test
    void tiradasSeparanProbabilidadTipoYCalidad() {
        assertTrue(GeneradorBotin.tirar(GOBLIN, azar(35)).isEmpty());
        var daga = GeneradorBotin.tirar(GOBLIN, azar(34, 24, 34)).orElseThrow();
        assertEquals("Daga curva astillada", daga.nombre());
        assertEquals(INFERIOR, daga.calidad());
        assertEquals(35, daga.precioVenta());
        assertEquals(69, daga.precioRecompra());
        assertEquals("Daga curva afilada", GeneradorBotin.tirar(GOBLIN, azar(34, 25, 85)).orElseThrow().nombre());
        assertEquals("Daga curva astillada", GeneradorBotin.tirar(GOBLIN, azar(34, 44, 34)).orElseThrow().nombre());
        assertEquals("Calzado ligero gastado", GeneradorBotin.tirar(GOBLIN, azar(34, 90, 34)).orElseThrow().nombre());
        assertEquals("Calzado ligero de buena factura", GeneradorBotin.tirar(GOBLIN, azar(34, 95, 85)).orElseThrow().nombre());
        assertEquals("Botas reforzadas templadas", GeneradorBotin.tirar(OGRO, azar(64, 80, 85)).orElseThrow().nombre());
        var botasPesadas = GeneradorBotin.tirar(OGRO, azar(64, 90, 85)).orElseThrow();
        assertEquals("Botas pesadas templadas", botasPesadas.nombre());
        assertEquals(8, botasPesadas.bonificaciones().defensa());
        assertTrue(GeneradorBotin.tirar(GOBLIN_ARQUERO, azar(40)).isEmpty());
        assertEquals("Arco goblin reforzado", GeneradorBotin.tirar(GOBLIN_ARQUERO, azar(39, 74, 85)).orElseThrow().nombre());
        assertEquals("daga_curva", GeneradorBotin.tirar(GOBLIN_ARQUERO, azar(39, 75, 35)).orElseThrow().codigo());
        var capucha = GeneradorBotin.tirar(GOBLIN, azar(0, 45, 35)).orElseThrow();
        assertEquals(NORMAL, capucha.calidad());
        var oscura = GeneradorBotin.tirar(CABALLERO_OSCURO, azar(74, 40, 85)).orElseThrow();
        assertEquals(SUPERIOR, oscura.calidad());
        assertEquals(-5, oscura.bonificaciones().velocidad());
        assertEquals(20, oscura.fuerzaMinima());
        assertEquals("Bastón de chamán ritual", GeneradorBotin.tirar(CHAMAN, azar(49, 29, 85)).orElseThrow().nombre());
        assertEquals("Túnica de chamán ritual", GeneradorBotin.tirar(CHAMAN, azar(49, 30, 85)).orElseThrow().nombre());
        assertEquals("tunica_chaman", GeneradorBotin.elegirBotinRobado(CHAMAN, azar(59, 35), 75, Set.of()).codigo());
        var proyectil = GeneradorBotin.tirar(CHAMAN, azar(49, 60)).orElseThrow();
        var comprado = CatalogoObjetos.tienda().stream()
                .filter(objeto -> objeto.codigo().equals("pergamino_proyectil")).findFirst().orElseThrow();
        var robado = GeneradorBotin.elegirBotinRobado(CHAMAN, azar(99), 75, Set.of());
        assertEquals("pergamino_proyectil", proyectil.codigo());
        assertEquals("pergamino_proyectil", robado.codigo());
        assertNull(proyectil.calidad());
        assertEquals(comprado.efecto(), proyectil.efecto());
        assertEquals(comprado.efecto(), robado.efecto());
        assertTrue(GeneradorBotin.tirar(DRAGON, azar()).isEmpty());
    }

    @Test
    void botinDraconicoUsaLaBallestaSuperiorYVentiscaAplicaEscarcha() {
        for (var tipo : List.of(DRACONIANO_CIMITARRA, DRACONIANO_BALLESTA)) {
            var robado = GeneradorBotin.elegirBotinRobado(tipo, azar(50), 75, Set.of());
            assertEquals("Ballesta dracónica", robado.nombre());
            assertEquals(SUPERIOR, robado.calidad());
        }
        var botinVorgath = GeneradorBotin.alVencer(DRAGON_ESCARCHA, Set.of(), azar(34, 85));
        assertEquals(List.of("pergamino_ventisca", "cetro_invierno", "armadura_escarcha"), botinVorgath.stream().map(Objeto::codigo).toList());
        var ventisca = botinVorgath.getFirst();
        assertTrue(GeneradorBotin.quedanObjetosParaRobar(DRAGON_ESCARCHA, Set.of()));
        assertEquals(List.of("cetro_invierno", "armadura_escarcha"),
                GeneradorBotin.alVencer(DRAGON_ESCARCHA, Set.of("pergamino_ventisca"), azar(34, 85))
                        .stream().map(Objeto::codigo).toList());
        assertEquals("armadura_escarcha", GeneradorBotin.elegirBotinRobado(DRAGON_ESCARCHA, azar(70, 35), 75, Set.of()).codigo());
        assertTrue(GeneradorBotin.quedanObjetosParaRobar(DRAGON_OBSIDIANA, Set.of()));
        assertEquals("espada_obsidiana", GeneradorBotin.elegirBotinRobado(DRAGON_OBSIDIANA, azar(49, 35), 75, Set.of()).codigo());
        assertEquals("armadura_obsidiana", GeneradorBotin.elegirBotinRobado(DRAGON_OBSIDIANA, azar(50, 35), 75, Set.of()).codigo());
        var mago = CatalogoHeroes.crearHeroe(MAGO);
        var guerrero = CatalogoHeroes.crearHeroe(GUERRERO);
        var ogro = CatalogoEnemigos.crear(OGRO);
        var combate = new Combate(List.of(mago, guerrero), List.of(ogro), azar());
        int saludInicial = ogro.getPvActuales();
        combate.usarConsumible(combate.getTurno(), mago.getId(), ventisca, null);
        assertTrue(ogro.getPvActuales() < saludInicial);
        assertTrue(ogro.tieneEstado(EstadoTemporal.ESCARCHA));

        guerrero.aplicarEstado(EstadoTemporal.ESCARCHA, 1);
        var interceptar = combate.getHabilidadesDisponibles().stream()
                .filter(habilidad -> habilidad.id().equals("interceptar")).findFirst().orElseThrow();
        assertEquals(8, interceptar.costePm());
        int pc = guerrero.getPmActuales();
        combate.ejecutar(new AccionCombate(combate.getTurno(), guerrero.getId(), interceptar.id(), null));
        assertEquals(pc - 8, guerrero.getPmActuales());
        assertFalse(guerrero.tieneEstado(EstadoTemporal.ESCARCHA));
    }

    @Test
    void ambosDraconianosLlevanBotasAladasYLaProbabilidadDeRoboMejoraSuCalidad() {
        for (var tipo : List.of(DRACONIANO_CIMITARRA, DRACONIANO_BALLESTA)) {
            var roboBajo = GeneradorBotin.elegirBotinRobado(tipo, azar(60, 18), 40, Set.of());
            var roboAlto = GeneradorBotin.elegirBotinRobado(tipo, azar(60, 18), 90, Set.of());
            assertEquals("botas_aladas", roboBajo.codigo());
            assertEquals(roboBajo.codigo(), roboAlto.codigo());
            assertEquals(INFERIOR, roboBajo.calidad());
            assertEquals(NORMAL, roboAlto.calidad());
            assertEquals(SUPERIOR, GeneradorBotin.elegirBotinRobado(tipo, azar(99, 70), 90, Set.of()).calidad());
        }
    }

    @Test
    void equipoDeLosDragonesAplicaSusEfectosEspeciales() {
        var stats = new EstadisticasBase(300, 40, 24, 10, 24, 10, 10, 0, 0);
        var guerrero = new Heroe(GUERRERO, stats);
        var enemigo = new Enemigo(GOBLIN, stats);
        var dragon = new Enemigo(DRAGON_ESCARCHA, stats);
        var bonos = java.util.Map.of("espada_obsidiana", 50, "cetro_invierno", 75, "ballesta_cazadragones", 50,
                "vara_draconica", 50, "aguijon_riscos", 50, "daga_colmillo", 50, "cimitarra_draconica", 30);
        bonos.forEach((codigo, bono) -> {
            var arma = CatalogoObjetos.equipo(codigo, NORMAL, false);
            var portador = new Heroe(arma.getClasesCompatibles().getFirst(), stats);
            portador.equipar(arma);
            assertEquals(bono.intValue(), arma.getBonoDanioContraDragones());
            double multiplicador = 1 + bono / 100.0;
            for (var ataque : List.of(portador.ataqueBasico(), arma.habilidad())) {
                int normal = CalculoCombate.danio(portador, enemigo, ataque, false);
                // El multiplicador se aplica antes de redondear el daño.
                double resistenciaHielo = ataque.estado() == EstadoTemporal.ESCARCHA ? 0.8 : 1.0;
                assertEquals(normal * multiplicador * resistenciaHielo,
                        CalculoCombate.danio(portador, dragon, ataque, false), 1.0);
            }
            int danioPergamino = CalculoCombate.danioPergamino(portador, enemigo, 100, false);
            assertEquals(Math.round(danioPergamino * multiplicador),
                    CalculoCombate.danioPergamino(portador, dragon, 100, false));
        });
        assertEquals(CalculoCombate.danioPergamino(guerrero, enemigo, 100, false),
                CalculoCombate.danioPergamino(guerrero, dragon, 100, false));
        var daga = CatalogoObjetos.habilidadArma("aguijon_riscos").orElseThrow();
        assertEquals(EstadoTemporal.ENVENENADO, daga.estado());
        assertEquals(2, daga.duracion());
        guerrero.equipar(CatalogoObjetos.equipo("armadura_obsidiana", NORMAL, false));
        assertEquals(70, guerrero.getResistenciaFuego());
        int danioBase = CalculoCombate.danioPergamino(guerrero, 100);
        assertEquals(Math.round(danioBase * .3), CalculoCombate.danioPergamino(guerrero, 100, true));
        assertEquals(2, CalculoCombate.danioQuemadura(guerrero));
    }

    @Test
    void armaduraDeEscarchaBloqueaElEstadoEnTodasSusCalidades() {
        var stats = new EstadisticasBase(300, 40, 24, 10, 24, 10, 1, 0, 0);
        for (var calidad : es.rpgbattlegauntlet.enums.Calidad.values()) {
            var guerrero = new Heroe(GUERRERO, stats);
            var vorgath = CatalogoEnemigos.crear(DRAGON_ESCARCHA);
            vorgath.registrarAccion();
            guerrero.equipar(CatalogoObjetos.equipo("armadura_escarcha", calidad, false));
            var combate = new Combate(List.of(guerrero), List.of(vorgath), azar());
            assertEquals("lanza_hielo", combate.getHistorial().getFirst().habilidad());
            assertTrue(combate.getHistorial().getFirst().danio() > 0);
            assertFalse(guerrero.tieneEstado(EstadoTemporal.ESCARCHA));
        }
    }

    @Test
    void recompensaSeEntregaUnaVezYElBotinSoloSeRecogeUnaVez() {
        var partida = primerEncuentro(azar(99, 99, 0, 0, 35));
        var combate = partida.getCombate();
        var recompensa = partida.getRecompensa();
        assertEquals(Equilibrio.oroRonda(1, 1, 3, 0), recompensa.oro());
        assertEquals(75, recompensa.experiencia());
        assertEquals(2, partida.getEquipo().getFirst().getNivel());
        assertEquals(3, partida.getEquipo().getFirst().getPuntos());
        assertThrows(IllegalStateException.class, () -> partida.actuar(new AccionCombate(
                combate.getTurno(), partida.getEquipo().get(1).getId(), "defender", null)));
        var botin = partida.getBotin().getFirst();
        partida.recoger(botin.id());
        assertThrows(IllegalArgumentException.class, () -> partida.recoger(botin.id()));
        partida.avanzarRonda(1);
        assertEquals(100 + recompensa.oro(), partida.getOro());
        assertTrue(partida.getInventario().contains(botin));
    }

    private static Partida trasPrimerEncuentro() {
        return primerEncuentro(azar());
    }

    private static Partida primerEncuentro(Random azar) {
        var partida = new Partida(azar);
        partida.seleccionarHeroes(List.of(GUERRERO, ARQUERO, MAGO));
        var combate = partida.iniciarCombate();
        var enemigo = combate.getEnemigos().getFirst();
        enemigo.recibirDanio(enemigo.getPvActuales() - 1);
        partida.actuar(new AccionCombate(combate.getTurno(), partida.getEquipo().get(1).getId(), "ataque_basico", enemigo.getId()));
        return partida;
    }

    private static Objeto objeto(Partida partida, String codigo) {
        return partida.getInventario().stream().filter(objeto -> objeto.codigo().equals(codigo)).findFirst().orElseThrow();
    }

    private static Random azar(Integer... tiradas) {
        var pendientes = new ArrayDeque<>(List.of(tiradas));
        return new Random(0) {
            @Override
            public int nextInt(int limite) {
                return pendientes.isEmpty() ? limite - 1 : pendientes.removeFirst();
            }
        };
    }
}
