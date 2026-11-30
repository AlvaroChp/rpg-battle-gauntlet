package es.rpgbattlegauntlet.model;

import es.rpgbattlegauntlet.algorithm.CalculoCombate;
import es.rpgbattlegauntlet.config.CatalogoEnemigos;
import es.rpgbattlegauntlet.config.CatalogoHabilidades;
import es.rpgbattlegauntlet.config.CatalogoHeroes;
import es.rpgbattlegauntlet.config.CatalogoObjetos;
import es.rpgbattlegauntlet.enums.Calidad;
import es.rpgbattlegauntlet.enums.ClaseHeroe;
import es.rpgbattlegauntlet.enums.TipoEnemigo;
import es.rpgbattlegauntlet.enums.EstadoTemporal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.ArrayDeque;
import java.util.List;
import java.util.random.RandomGenerator;

import static es.rpgbattlegauntlet.enums.ClaseHeroe.*;
import static org.junit.jupiter.api.Assertions.*;

class CombateTest {

    @ParameterizedTest
    @CsvSource({"MAGO,vara_kryptoi,Pulso de vara", "SANADOR,baculo_clerigo,Pulso de vara", "PICARO,daga,Puñalada",
            "GUERRERO,daga,Puñalada", "PICARO,espada_basica,Espadazo", "GUERRERO,espada_basica,Espadazo",
            "GUERRERO,espada_acero,Mandoble", "GUERRERO,espada_pesada,Mandoble", "GUERRERO,espada_obsidiana,Mandoble",
            "GUERRERO,espada_maldita,Espadazo",
            "ARQUERO,arco_corto,Disparo", "ARQUERO,ballesta,Disparo"})
    void ataqueBasicoUsaElNombreDelArmaEnElMenuYElHistorial(ClaseHeroe clase, String codigo, String nombre) {
        var heroe = new Heroe(clase, new EstadisticasBase(150, 90, 25, 15, 25, 13, 20, 0, 0));
        heroe.equipar(CatalogoObjetos.equipo(codigo, Calidad.NORMAL, false));
        var objetivo = rival(150, 1, 0, 0, 1, 0);
        var combate = new Combate(List.of(heroe), List.of(objetivo), azar(99, 99));
        var ataque = combate.getHabilidadesDelTurno().getFirst();
        assertEquals(nombre, ataque.nombre());
        assertEquals(0, ataque.costePm());
        actuar(combate, heroe, "ataque_basico", objetivo);
        assertEquals(nombre, combate.getHistorial().getFirst().nombreHabilidad());
    }

    @Test
    void pulsoDeVaraUsaTodaLaInteligenciaYFuncionaSinPc() {
        var mago = new Heroe(MAGO, new EstadisticasBase(75, 100, 4, 5, 24, 14, 20, 0, 0));
        mago.equipar(CatalogoObjetos.equipo("vara_mago", Calidad.NORMAL, false));
        mago.consumirMagia(mago.getPmActuales());
        var objetivo = rival(150, 1, 50, 3, 1, 100);
        var combate = new Combate(List.of(mago), List.of(objetivo), azar(0, 0));

        actuar(combate, mago, "ataque_basico", objetivo);

        assertEquals(29, combate.getHistorial().getFirst().danio());
        assertEquals(0, mago.getPmActuales());
    }

    @Test
    void dosDagasResuelvenPorSeparadoAmbosGolpesBasicosYEspecialesAlSetentaYCincoPorCiento() {
        var picaro = new Heroe(PICARO, new EstadisticasBase(150, 25, 20, 0, 5, 0, 20, 0, 0));
        picaro.equipar(CatalogoObjetos.equipo("daga", Calidad.NORMAL, false));
        picaro.equipar(CatalogoObjetos.equipo("daga_curva", Calidad.NORMAL, false), false,
                es.rpgbattlegauntlet.enums.RanuraEquipo.DAGA_SECUNDARIA);
        var objetivo = rival(300, 1, 0, 0, 1, 0);
        var combate = new Combate(List.of(picaro), List.of(objetivo), azarFijo(99));
        assertEquals("Puñalada doble", combate.getHabilidadesDelTurno().getFirst().nombre());

        actuar(combate, picaro, "ataque_basico", objetivo);
        assertEquals(List.of(35, 39), combate.getHistorial().stream().map(EventoCombate::danio).toList());
        assertEquals(25, picaro.getPmActuales());
        actuar(combate, objetivo, "defender", null);
        objetivo.retirarEstado(EstadoTemporal.DEFENSA);

        actuar(combate, picaro, Heroe.ESPECIAL_DAGAS_DOBLES, objetivo);
        var golpes = combate.getHistorial().subList(3, 5);
        assertEquals(List.of("estocada_rapida", "corte_al_tendon"), golpes.stream().map(EventoCombate::habilidad).toList());
        assertEquals(List.of(38, 44), golpes.stream().map(EventoCombate::danio).toList());
        assertEquals(18, picaro.getPmActuales());
        assertTrue(objetivo.tieneEstado(EstadoTemporal.RALENTIZACION));
    }

    @Test
    void lasHabilidadesDelPicaroSePuedenMostrarAunqueNoTengaPc() {
        var picaro = CatalogoHeroes.crearHeroe(PICARO);
        picaro.equipar(CatalogoObjetos.equipo("daga", Calidad.NORMAL, true));
        picaro.consumirMagia(picaro.getPmActuales());
        var combate = new Combate(List.of(picaro), List.of(rival(100, 1, 0, 0, 1, 0)), azar());
        assertEquals(List.of("ataque_basico", "defender"),
                combate.getHabilidadesDisponibles().stream().map(Habilidad::id).toList());
        var habilidades = combate.getHabilidadesDelTurno();
        assertTrue(habilidades.stream().anyMatch(h -> h.id().equals("robar") && h.costePm() == 5));
        assertTrue(habilidades.stream().anyMatch(h -> h.id().equals("estocada_rapida") && h.costePm() == 3));
    }

    @Test
    void bendicionSeRegistraYProtegeAntesDelTurnoEnemigo() {
        var sanadora = new Heroe(SANADOR, new EstadisticasBase(100, 90, 5, 8, 15, 13, 20, 0, 0));
        var guerrero = CatalogoHeroes.crearHeroe(GUERRERO);
        guerrero.recibirDanio(10);
        var caballero = CatalogoEnemigos.crear(TipoEnemigo.CABALLERO_OSCURO);
        int danioSinBendicion = CalculoCombate.danio(caballero, guerrero, CatalogoEnemigos.ESPADA_MALDITA, false);
        var combate = new Combate(List.of(sanadora, guerrero), List.of(caballero), azar(0, 99, 99));

        actuar(combate, sanadora, "bendicion", guerrero);

        var bendicion = combate.getHistorial().get(0);
        assertEquals("bendicion", bendicion.habilidad());
        assertTrue(bendicion.cambioEstados().antes().isEmpty());
        assertEquals(2, bendicion.cambioEstados().despues().get(EstadoTemporal.BENDICION));
        var golpe = combate.getHistorial().get(1);
        assertEquals(guerrero.getId(), golpe.objetivo());
        assertEquals(Math.round(danioSinBendicion * .75), golpe.danio());
    }

    @ParameterizedTest
    @CsvSource({"100,50,99,99,36,18", "100,50,99,0,54,27", "15,50,99,99,15,7",
            "100,98,99,99,36,2", "100,50,0,99,0,0"})
    void sangriaRitualCuraSegunDanioRealSinSuperarLosPvMaximos(int pvRival, int pvPortador,
            int tiradaEsquiva, int tiradaCritico, int danio, int curacion) {
        var picaro = new Heroe(PICARO, new EstadisticasBase(100, 25, 12, 6, 4, 7, 17, 20, 15));
        picaro.equipar(CatalogoObjetos.equipo("daga_ritual", Calidad.NORMAL, false));
        picaro.recibirDanio(100 - pvPortador);
        var objetivo = rival(pvRival, 1, 6, 0, 1, 10);
        var combate = new Combate(List.of(picaro), List.of(objetivo), azar(tiradaEsquiva, tiradaCritico));

        actuar(combate, picaro, "sangria_ritual", objetivo);

        var evento = combate.getHistorial().getFirst();
        assertEquals(danio, evento.danio());
        assertEquals(curacion, evento.curacionActor());
        assertEquals(pvPortador + curacion, picaro.getPvActuales());
        assertEquals(pvRival - danio, objetivo.getPvActuales());
        assertEquals(20, picaro.getPmActuales());
    }

    @ParameterizedTest
    @CsvSource({"GUERRERO", "PICARO"})
    void furiaMalditaAumentaConLaVidaPerdidaYDesapareceAlCambiarDeArma(ClaseHeroe clase) {
        var portador = new Heroe(clase, new EstadisticasBase(100, 30, 22, 0, 10, 0, 8, 0, 0));
        var objetivo = rival(200, 1, 0, 0, 1, 0);
        var ataque = CatalogoHabilidades.ATAQUE_BASICO;
        portador.equipar(CatalogoObjetos.equipo("espada_maldita", Calidad.NORMAL, false));

        assertEquals(72, CalculoCombate.danio(portador, objetivo, ataque, false));
        int danoHabilidadConVidaCompleta = CalculoCombate.danio(portador, objetivo, portador.habilidadArma(), false);
        portador.recibirDanio(50);
        assertEquals(108, CalculoCombate.danio(portador, objetivo, ataque, false));
        assertEquals(Math.round(danoHabilidadConVidaCompleta * 1.5),
                CalculoCombate.danio(portador, objetivo, portador.habilidadArma(), false));
        portador.recibirDanio(49);
        assertEquals(143, CalculoCombate.danio(portador, objetivo, ataque, false));
        portador.recibirCuracion(99);
        assertEquals(72, CalculoCombate.danio(portador, objetivo, ataque, false));
        portador.recibirDanio(99);
        portador.equipar(CatalogoObjetos.equipo("espada_basica", Calidad.NORMAL, false));
        assertEquals(52, CalculoCombate.danio(portador, objetivo, ataque, false));
    }

    @Test
    void filoFantasmaSoloSeAplicaALosAtaquesDelHacha() {
        var guerrero = new Heroe(GUERRERO, new EstadisticasBase(100, 30, 20, 0, 10, 0, 20, 0, 0));
        var objetivo = rival(200, 1, 50, 50, 1, 0);
        guerrero.equipar(CatalogoObjetos.equipo("hacha_espectral", Calidad.NORMAL, false));

        assertEquals(62, CalculoCombate.danio(guerrero, objetivo, guerrero.ataqueBasico(), false));
        assertEquals(72, CalculoCombate.danio(guerrero, objetivo, guerrero.habilidadArma(), false));

        objetivo.aplicarEstado(EstadoTemporal.PROTECCION_50, 2);
        var combate = new Combate(List.of(guerrero), List.of(objetivo), azar());
        var pergamino = CatalogoObjetos.pergamino("pergamino_proyectil");
        combate.usarConsumible(combate.getTurno(), guerrero.getId(), pergamino, objetivo.getId());
        assertEquals(CalculoCombate.danioPergamino(objetivo, 65), combate.getHistorial().getFirst().danio());

        guerrero.equipar(CatalogoObjetos.equipo("espada_basica", Calidad.NORMAL, false));
        assertEquals(0, guerrero.getPenetracionFiloFantasma());
        assertEquals(CalculoCombate.danioPergamino(objetivo, 65),
                CalculoCombate.danioPergamino(guerrero, objetivo, 65, false));
    }

    @Test
    void rifleYSableIgnoranDefensasPeroSePuedenEsquivar() {
        var forastero = CatalogoHeroes.crearHeroe(FORASTERO);
        for (String arma : List.of("rifle_luz", "sable_luz")) {
            forastero.equipar(CatalogoObjetos.equipo(arma, null, true));
            var blindado = rival(500, 1, 100, 100, 1, 100);
            var sinDefensas = rival(500, 1, 0, 0, 1, 0);
            for (var habilidad : List.of(forastero.ataqueBasico(), forastero.habilidadArma())) {
                assertEquals(CalculoCombate.danio(forastero, sinDefensas, habilidad, false),
                        CalculoCombate.danio(forastero, blindado, habilidad, false));
            }
            var combate = new Combate(List.of(forastero), List.of(blindado), azarFijo(99));
            actuar(combate, forastero, "ataque_basico", blindado);
            assertTrue(combate.getHistorial().getFirst().esquivado());
            assertEquals(500, blindado.getPvActuales());
        }
    }

    @Test
    void losDragonesInmunesAQuemaduraRecibenLaMitadDelDanioDeFuego() {
        var mago = CatalogoHeroes.crearHeroe(MAGO);
        for (var tipo : List.of(TipoEnemigo.DRAGON, TipoEnemigo.DRAGON_ESCARCHA, TipoEnemigo.DRAGON_OBSIDIANA,
                TipoEnemigo.DIOS_DRAGON, TipoEnemigo.GUIVERNO, TipoEnemigo.DRACONIANO_CIMITARRA, TipoEnemigo.DRACONIANO_BALLESTA)) {
            var enemigo = CatalogoEnemigos.crear(tipo);
            var referencia = new Combatiente(enemigo.getEstadisticasBase());
            assertTrue(tipo.esDragon());
            double factor = tipo == TipoEnemigo.GUIVERNO ? 1.0 : 0.5;
            var fuego = CatalogoEnemigos.BOLA_FUEGO;
            assertEquals(Math.round(CalculoCombate.danio(mago, referencia, fuego, false) * factor),
                    CalculoCombate.danio(mago, enemigo, fuego, false));
            assertEquals(Math.round(CalculoCombate.danioPergamino(referencia, 100, true) * factor),
                    CalculoCombate.danioPergamino(enemigo, 100, true));
            assertEquals(CalculoCombate.danioPergamino(referencia, 100),
                    CalculoCombate.danioPergamino(enemigo, 100));
        }
    }

    @Test
    void elVerdugoIgnoraLaMitadDeLaDefensaOResistencia() {
        var verdugo = new Enemigo(TipoEnemigo.VERDUGO_ESPECTRAL,
                new EstadisticasBase(100, 30, 20, 0, 30, 0, 8, 0, 0));
        var objetivo = rival(200, 1, 20, 20, 1, 0);
        var referencia = rival(200, 1, 10, 10, 1, 0);
        var atacanteSinFilo = new Combatiente(verdugo.getEstadisticasBase());
        for (var ataque : List.of(CatalogoEnemigos.TAJO_ESPECTRAL, CatalogoEnemigos.BOLA_FUEGO)) {
            assertEquals(CalculoCombate.danio(atacanteSinFilo, referencia, ataque, false),
                    CalculoCombate.danio(verdugo, objetivo, ataque, false));
        }
    }

    @Test
    void elCaballeroOscuroGanaUnQuincePorCientoDeDanioFisicoAMediaVida() {
        var caballero = new Enemigo(TipoEnemigo.CABALLERO_OSCURO,
                new EstadisticasBase(100, 30, 20, 0, 14, 0, 8, 0, 0), 2);
        var objetivo = rival(200, 1, 0, 0, 1, 0);
        var espada = CatalogoEnemigos.ESPADA_MALDITA;
        var reaccion = CatalogoEnemigos.CONTRAATAQUE;
        var hechizo = CatalogoEnemigos.BOLA_FUEGO;
        int contraataqueInicial = CalculoCombate.danio(caballero, objetivo, reaccion, false);
        int magiaInicial = CalculoCombate.danio(caballero, objetivo, hechizo, false);
        assertEquals(96, CalculoCombate.danio(caballero, objetivo, espada, false));

        caballero.recibirDanio(50);

        assertEquals(110, CalculoCombate.danio(caballero, objetivo, espada, false));
        assertEquals(Math.round(contraataqueInicial * 1.15),
                CalculoCombate.danio(caballero, objetivo, reaccion, false));
        assertEquals(magiaInicial, CalculoCombate.danio(caballero, objetivo, hechizo, false));
    }

    @ParameterizedTest
    @CsvSource({"false,false,15", "true,false,15", "false,true,8", "true,true,8"})
    void interceptarProtegeAlGuerreroAunqueElGolpeVayaDirigidoAlMago(boolean apuntaAlMago, boolean llevaEscudo, int danio) {
        var guerrero = CatalogoHeroes.crearHeroe(GUERRERO);
        if (llevaEscudo) {
            guerrero.equipar(CatalogoObjetos.equipo("espada_basica", Calidad.NORMAL, true));
            guerrero.equipar(CatalogoObjetos.equipo("escudo", Calidad.NORMAL, false));
        }
        var mago = CatalogoHeroes.crearHeroe(MAGO);
        var enemigo = rival(100, 20, 0, 0, 1, 0);
        var combate = new Combate(List.of(guerrero, mago), List.of(enemigo), azar(99, 99));
        actuar(combate, mago, "defender", null);
        assertTrue(combate.getHabilidadesDisponibles().stream().noneMatch(habilidad -> habilidad.id().equals("guardia")));
        actuar(combate, guerrero, "interceptar", null);
        actuar(combate, enemigo, "ataque_basico", apuntaAlMago ? mago : guerrero);
        var golpe = combate.getHistorial().getLast();
        assertEquals(guerrero.getId(), golpe.objetivo());
        assertEquals(danio, golpe.danio());
        assertEquals(75, mago.getPvActuales());
        assertEquals(16, guerrero.getPmActuales());
        assertFalse(guerrero.tieneEstado(EstadoTemporal.INTERCEPTANDO));
        assertEquals(apuntaAlMago, combate.getHistorial().stream().anyMatch(e -> e.habilidad().equals("golpe_interceptado")));
    }

    @Test
    void defenderseConEscudoReduceUn65PorCientoSoloMientrasDuraLaDefensa() {
        var guerrero = CatalogoHeroes.crearHeroe(GUERRERO);
        guerrero.equipar(CatalogoObjetos.equipo("espada_basica", Calidad.NORMAL, true));
        guerrero.equipar(CatalogoObjetos.equipo("escudo", Calidad.NORMAL, false));
        var enemigo = rival(100, 20, 0, 0, 1, 0);
        var combate = new Combate(List.of(guerrero), List.of(enemigo), azar(99, 99, 99, 99));
        actuar(combate, guerrero, "defender", null);
        assertEquals(65, guerrero.getReduccionDanio());
        actuar(combate, enemigo, "ataque_basico", guerrero);
        assertEquals(8, combate.getHistorial().getLast().danio());
        actuar(combate, guerrero, "ataque_basico", enemigo);
        assertEquals(0, guerrero.getReduccionDanio());
    }

    @Test
    void ataqueFisicoDistingueEsquivaYCriticoYAplicaDefensa() {
        var guerrero = CatalogoHeroes.crearHeroe(GUERRERO);
        var rival = rival(100, 10, 40, 0, 5, 10);
        var combate = new Combate(List.of(guerrero), List.of(rival), azar(5, 10, 0));

        actuar(combate, guerrero, "ataque_basico", rival);
        actuar(combate, rival, "defender", null);
        actuar(combate, guerrero, "golpe_poderoso", rival);

        assertTrue(combate.getHistorial().getFirst().esquivado());
        assertEquals(0, combate.getHistorial().getFirst().danio());
        var golpe = combate.getHistorial().getLast();
        assertTrue(golpe.critico());
        assertEquals(10, golpe.danio());
        assertEquals(90, rival.getPvActuales());
        assertEquals(15, guerrero.getPmActuales());
    }

    @ParameterizedTest
    @CsvSource({"GUERRERO,escudo_magico,40", "PICARO,escudo_magico,40", "GUERRERO,escudo,0",
            "PICARO,escudo,0", "MAGO,,40", "SANADOR,,40", "ARQUERO,,0"})
    void defenderseReduceLaMagiaSegunLaClaseYElEscudo(ClaseHeroe clase, String escudo, int reduccion) {
        var heroe = CatalogoHeroes.crearHeroe(clase);
        if (escudo != null) {
            heroe.equipar(CatalogoObjetos.equipo("daga", Calidad.NORMAL, true));
            heroe.equipar(CatalogoObjetos.equipo(escudo, Calidad.NORMAL, false));
        }
        var enemigo = rival(100, 20, 0, 0, 1, 0);
        var combate = new Combate(List.of(heroe), List.of(enemigo), azar());
        var hechizo = CatalogoEnemigos.BOLA_FUEGO;
        int danioInicial = CalculoCombate.danio(enemigo, heroe, hechizo, false);
        int danioPergaminoInicial = CalculoCombate.danioPergamino(heroe, 100);

        actuar(combate, heroe, "defender", null);

        assertEquals(Math.round(danioInicial * (100 - reduccion) / 100.0),
                CalculoCombate.danio(enemigo, heroe, hechizo, false));
        assertEquals(Math.round(danioPergaminoInicial * (100 - reduccion) / 100.0),
                CalculoCombate.danioPergamino(heroe, 100));
    }

    @Test
    void descargaArcanaResuelveCadaEnemigoYOmiteDerrotadosEnLaCola() {
        var mago = CatalogoHeroes.crearHeroe(MAGO);
        var primero = rival(12, 1, 100, 2, 5, 0);
        var segundo = rival(100, 1, 100, 18, 5, 0);
        var combate = new Combate(List.of(mago), List.of(primero, segundo), azar(99, 99, 99, 99));

        actuar(combate, mago, "descarga_arcana", null);

        assertEquals(List.of(12, 14), combate.getHistorial().stream().map(EventoCombate::danio).toList());
        assertEquals(87, mago.getPmActuales());
        assertEquals(List.of(segundo), combate.getOrdenActuacion());
        actuar(combate, segundo, "defender", null);
        assertThrows(IllegalArgumentException.class, () -> actuar(combate, mago, "bola_fuego", primero));
        assertEquals(87, mago.getPmActuales());
    }

    @Test
    void ataqueMagicoSoloTiraElEstadoSiEsDeFuego() {
        var mago = CatalogoHeroes.crearHeroe(MAGO);
        var rival = rival(120, 1, 0, 0, 5, 100);
        var combate = new Combate(List.of(mago), List.of(rival), azar(99));
        actuar(combate, mago, "bola_fuego", rival);
        var golpe = combate.getHistorial().getLast();
        assertEquals(48, golpe.danio());
        assertFalse(golpe.esquivado());
        assertFalse(golpe.critico());
    }

    @ParameterizedTest
    @CsvSource({"NINGUNO,49,true", "NINGUNO,50,false", "DEFENSA,24,true", "DEFENSA,25,false",
            "BENDICION,24,true", "BENDICION,25,false", "PROTECCION_50,49,true"})
    void defenderseYBendicionReducenLaProbabilidadDeQuemaduraYVeneno(String proteccion, int tirada, boolean aplica) {
        var mago = CatalogoHeroes.crearHeroe(MAGO);
        var arquera = CatalogoHeroes.crearHeroe(ARQUERO);
        arquera.equipar(es.rpgbattlegauntlet.config.CatalogoObjetos.equipo("arco_goblin",
                es.rpgbattlegauntlet.enums.Calidad.NORMAL, false));
        var objetivoFuego = rival(150, 1, 0, 0, 1, 0);
        var objetivoFlecha = rival(150, 1, 0, 0, 1, 0);
        if (!proteccion.equals("NINGUNO")) {
            var estado = EstadoTemporal.valueOf(proteccion);
            objetivoFuego.aplicarEstado(estado, 1);
            objetivoFlecha.aplicarEstado(estado, 1);
        }
        var combate = new Combate(List.of(mago, arquera), List.of(objetivoFuego, objetivoFlecha), azar(99, 99, tirada, tirada));
        actuar(combate, arquera, "flecha_envenenada", objetivoFlecha);
        actuar(combate, mago, "bola_fuego", objetivoFuego);
        assertEquals(aplica, objetivoFlecha.tieneEstado(EstadoTemporal.ENVENENADO));
        assertEquals(aplica, objetivoFuego.tieneEstado(EstadoTemporal.QUEMADO));
        if (aplica) {
            int pv = objetivoFuego.getPvActuales();
            actuar(combate, objetivoFuego, "defender", null);
            assertEquals(pv - 3, objetivoFuego.getPvActuales());
            assertEquals(1, objetivoFuego.getEstados().get(EstadoTemporal.QUEMADO));
        }
    }

    @Test
    void elGolpeMortalLimpiaLosEstadosAunqueElCombateContinue() {
        var guerrero = CatalogoHeroes.crearHeroe(GUERRERO);
        var objetivo = rival(1, 1, 0, 0, 1, 0);
        var otro = rival(200, 1, 0, 0, 1, 0);
        objetivo.aplicarEstado(EstadoTemporal.QUEMADO, 2);
        var combate = new Combate(List.of(guerrero), List.of(objetivo, otro), azarFijo(99));
        actuar(combate, guerrero, "ataque_basico", objetivo);
        assertTrue(otro.estaVivo());
        assertTrue(objetivo.getEstados().isEmpty());
        var golpe = combate.getHistorial().getFirst();
        assertEquals(2, golpe.cambioEstados().antes().get(EstadoTemporal.QUEMADO));
        assertTrue(golpe.cambioEstados().despues().isEmpty());
    }

    @Test
    void laQuemaduraMortalTambienEliminaLosDemasEstados() {
        var aliado = new Heroe(GUERRERO, new EstadisticasBase(100, 20, 15, 10, 5, 5, 20, 0, 0));
        var sanadora = CatalogoHeroes.crearHeroe(SANADOR);
        var enemigo = rival(200, 1, 0, 0, 1, 0);
        aliado.recibirDanio(99);
        aliado.aplicarEstado(EstadoTemporal.QUEMADO, 2);
        aliado.aplicarEstado(EstadoTemporal.BENDICION, 2);
        var combate = new Combate(List.of(aliado, sanadora), List.of(enemigo), azarFijo(99));
        actuar(combate, aliado, "defender", null);
        assertTrue(sanadora.estaVivo());
        assertTrue(aliado.getEstados().isEmpty());
        var quemadura = combate.getHistorial().stream().filter(e -> e.habilidad().equals("quemadura")).findFirst().orElseThrow();
        assertTrue(quemadura.cambioEstados().antes().containsKey(EstadoTemporal.BENDICION));
        assertTrue(quemadura.cambioEstados().despues().isEmpty());
    }

    @Test
    void quemaduraReduceVelocidadSinSumarseARalentizacion() {
        var objetivo = rival(300, 1, 0, 0, 12, 0);
        objetivo.aplicarEstado(EstadoTemporal.QUEMADO, 2);
        assertEquals(6, CalculoCombate.danioQuemadura(objetivo));
        assertEquals(8, objetivo.getVelocidadEfectiva());
        objetivo.aplicarEstado(EstadoTemporal.RALENTIZACION, 1);
        assertEquals(8, objetivo.getVelocidadEfectiva());
    }

    @ParameterizedTest
    @CsvSource({"ataque_basico,12", "bendicion,12", "defender,6", "pocion_roja,6", "pergamino_proyectil,6"})
    void elVenenoSeAgravaSalvoAlDefenderseOUsarConsumibles(String accion, int esperado) {
        var sanadora = new Heroe(SANADOR, new EstadisticasBase(300, 40, 15, 0, 20, 0, 20, 0, 0));
        var objetivo = rival(300, 1, 0, 0, 1, 0);
        sanadora.recibirDanio(100);
        sanadora.aplicarEstado(EstadoTemporal.ENVENENADO, 2);
        var combate = new Combate(List.of(sanadora), List.of(objetivo), azarFijo(99));

        switch (accion) {
            case "pergamino_proyectil" -> combate.usarConsumible(combate.getTurno(), sanadora.getId(),
                    CatalogoObjetos.pergamino(accion), objetivo.getId());
            case "pocion_roja" -> combate.usarConsumible(combate.getTurno(), sanadora.getId(),
                    CatalogoObjetos.regaloInicial(GUERRERO), sanadora.getId());
            case "ataque_basico" -> actuar(combate, sanadora, accion, objetivo);
            case "bendicion" -> actuar(combate, sanadora, accion, sanadora);
            default -> actuar(combate, sanadora, accion, null);
        }

        var veneno = combate.getHistorial().stream().filter(evento -> evento.habilidad().equals("veneno"))
                .findFirst().orElseThrow();
        assertEquals(esperado, veneno.danio());
    }

    @Test
    void sylenReduceLaQuemaduraYUnaEscarchaQueNormalmenteSeriaSegura() {
        for (int tirada : List.of(24, 25, 49, 50)) {
            var gabriel = CatalogoHeroes.crearHeroe(FORASTERO);
            gabriel.equipar(CatalogoObjetos.equipo("mono_combate", null, true));
            var chaman = new Enemigo(TipoEnemigo.CHAMAN, new EstadisticasBase(300, 80, 5, 5, 14, 12, 9, 5, 5));
            var combate = new Combate(List.of(gabriel), List.of(chaman), azarFijo(tirada));
            actuar(combate, gabriel, "ataque_basico", chaman);
            assertEquals(tirada < 25, gabriel.tieneEstado(EstadoTemporal.QUEMADO));

            var conUniforme = CatalogoHeroes.crearHeroe(FORASTERO);
            conUniforme.equipar(CatalogoObjetos.equipo("mono_combate", null, true));
            var vorgath = CatalogoEnemigos.crear(TipoEnemigo.DRAGON_ESCARCHA);
            var combateHelado = new Combate(List.of(conUniforme), List.of(vorgath), azarFijo(tirada));
            actuar(combateHelado, conUniforme, "defender", null);
            actuar(combateHelado, conUniforme, "defender", null);
            assertEquals(tirada < 50, conUniforme.tieneEstado(EstadoTemporal.ESCARCHA));
        }
    }

    @Test
    void elFuegoEnemigoQuitaEscarchaYLaQuemaduraPuedeEntrarEnUnTurnoPosterior() {
        var heroe = new Heroe(GUERRERO, new EstadisticasBase(300, 40, 15, 10, 10, 5, 20, 0, 0));
        var chaman = CatalogoEnemigos.crear(TipoEnemigo.CHAMAN);
        heroe.aplicarEstado(EstadoTemporal.ESCARCHA, 2);
        var combate = new Combate(List.of(heroe), List.of(chaman), azarFijo(0));

        actuar(combate, heroe, "defender", null);

        var fuego = combate.getHistorial().getLast();
        assertEquals("fuego_chaman", fuego.habilidad());
        assertTrue(fuego.danio() > 0);
        assertEquals(1, fuego.cambioEstados().antes().get(EstadoTemporal.ESCARCHA));
        assertFalse(heroe.tieneEstado(EstadoTemporal.ESCARCHA));
        assertFalse(heroe.tieneEstado(EstadoTemporal.QUEMADO));

        actuar(combate, heroe, "defender", null);
        assertTrue(heroe.tieneEstado(EstadoTemporal.QUEMADO));
    }

    @Test
    void ventiscaAplicaDosTurnosDeEscarchaYLlamaradaLaEliminaSinQuemar() {
        var mago = new Heroe(MAGO, new EstadisticasBase(300, 40, 15, 10, 20, 5, 20, 0, 0));
        var objetivo = rival(300, 1, 0, 0, 1, 0);
        var combate = new Combate(List.of(mago), List.of(objetivo), azarFijo(0));
        combate.usarConsumible(combate.getTurno(), mago.getId(),
                CatalogoObjetos.pergamino("pergamino_ventisca"), null);
        assertEquals(2, objetivo.getEstados().get(EstadoTemporal.ESCARCHA));

        actuar(combate, objetivo, "defender", null);
        combate.usarConsumible(combate.getTurno(), mago.getId(),
                CatalogoObjetos.pergamino("pergamino_llamarada"), objetivo.getId());

        assertFalse(objetivo.tieneEstado(EstadoTemporal.ESCARCHA));
        assertFalse(objetivo.tieneEstado(EstadoTemporal.QUEMADO));
    }

    @Test
    void elDiosDragonAtacaConHieloYDespuesElFuegoDisipaLaEscarchaDelGrupo() {
        var guerrero = new Heroe(GUERRERO, new EstadisticasBase(500, 50, 20, 10, 10, 10, 20, 0, 0));
        var mago = new Heroe(MAGO, new EstadisticasBase(500, 50, 10, 10, 20, 10, 19, 0, 0));
        var dios = CatalogoEnemigos.crear(TipoEnemigo.DIOS_DRAGON);
        var combate = new Combate(List.of(guerrero, mago), List.of(dios), azarFijo(0));
        for (int i = 0; i < 2; i++) {
            actuar(combate, guerrero, "defender", null);
            actuar(combate, mago, "defender", null);
        }
        for (var heroe : List.of(guerrero, mago)) {
            assertEquals(2, heroe.getEstados().get(EstadoTemporal.ESCARCHA));
        }

        actuar(combate, guerrero, "defender", null);
        actuar(combate, mago, "defender", null);

        var aliento = combate.getHistorial().stream().filter(evento -> evento.habilidad().equals("aliento_ancestral")).toList();
        assertEquals(2, aliento.size());
        for (var golpe : aliento) {
            assertTrue(golpe.danio() > 0);
            assertEquals(1, golpe.cambioEstados().antes().get(EstadoTemporal.ESCARCHA));
            assertFalse(golpe.cambioEstados().despues().containsKey(EstadoTemporal.ESCARCHA));
            assertFalse(golpe.cambioEstados().despues().containsKey(EstadoTemporal.QUEMADO));
        }
    }

    @Test
    void rupturaDelVinculoCompruebaLosPcAlPrepararYAlLanzar() {
        var guerrero = new Heroe(GUERRERO, new EstadisticasBase(500, 50, 20, 10, 10, 10, 20, 0, 0));
        var dios = CatalogoEnemigos.crear(TipoEnemigo.DIOS_DRAGON);
        dios.recibirDanio(dios.getPvActuales() * 3 / 4);
        dios.consumirMagia(dios.getPmActuales() - 29);
        var combate = new Combate(List.of(guerrero), List.of(dios), azarFijo(0));
        actuar(combate, guerrero, "defender", null);
        assertEquals("garra_ancestral", combate.getHistorial().getLast().habilidad());
        assertEquals(29, dios.getPmActuales());

        dios.recuperarMagia(1);
        actuar(combate, guerrero, "defender", null);
        assertEquals("preparar_ruptura", combate.getHistorial().getLast().habilidad());
        assertEquals(30, dios.getPmActuales());

        actuar(combate, guerrero, "defender", null);
        assertEquals("ruptura_vinculo", combate.getHistorial().getLast().habilidad());
        assertEquals(0, dios.getPmActuales());
    }

    @Test
    void escarchaPuedeImpedirUnaRupturaYaPreparada() {
        var guerrero = new Heroe(GUERRERO, new EstadisticasBase(500, 50, 20, 10, 10, 10, 20, 0, 0));
        var dios = CatalogoEnemigos.crear(TipoEnemigo.DIOS_DRAGON);
        dios.recibirDanio(dios.getPvActuales() * 3 / 4);
        dios.consumirMagia(dios.getPmActuales() - 30);
        var combate = new Combate(List.of(guerrero), List.of(dios), azarFijo(0));
        actuar(combate, guerrero, "defender", null);
        assertTrue(dios.tieneEstado(EstadoTemporal.CARGA_RUPTURA_VINCULO));

        dios.aplicarEstado(EstadoTemporal.ESCARCHA, 2);
        actuar(combate, guerrero, "defender", null);
        assertEquals("garra_ancestral", combate.getHistorial().getLast().habilidad());
        assertEquals(30, dios.getPmActuales());
    }

    @Test
    void purificacionEvitaElDanioPendienteYProtegeContraLosTresEstados() {
        var mago = new Heroe(MAGO, new EstadisticasBase(300, 40, 15, 10, 20, 5, 20, 0, 0));
        var objetivo = rival(300, 1, 0, 0, 1, 0);
        for (var estado : List.of(EstadoTemporal.ENVENENADO, EstadoTemporal.QUEMADO, EstadoTemporal.ESCARCHA)) {
            mago.aplicarEstado(estado, 2);
        }
        mago.aplicarEstado(EstadoTemporal.BENDICION, 2);
        var combate = new Combate(List.of(mago), List.of(objetivo), azarFijo(99));
        combate.usarConsumible(combate.getTurno(), mago.getId(),
                CatalogoObjetos.pergamino("pergamino_purificacion"), mago.getId());

        assertEquals(300, mago.getPvActuales());
        assertEquals(2, mago.getEstados().get(EstadoTemporal.PURIFICADO));
        assertTrue(mago.tieneEstado(EstadoTemporal.BENDICION));
        for (var estado : List.of(EstadoTemporal.ENVENENADO, EstadoTemporal.QUEMADO, EstadoTemporal.ESCARCHA)) {
            assertFalse(mago.tieneEstado(estado));
            mago.aplicarEstado(estado, 2);
            assertFalse(mago.tieneEstado(estado));
        }
    }

    @Test
    void regresionLimpiaAmbosBandosYQuitaLaMarcaDelVerdugo() {
        var mago = new Heroe(MAGO, new EstadisticasBase(300, 40, 15, 10, 20, 5, 24, 0, 0));
        var guerrero = new Heroe(GUERRERO, new EstadisticasBase(300, 40, 15, 10, 20, 5, 20, 0, 0));
        var verdugo = CatalogoEnemigos.crear(TipoEnemigo.VERDUGO_ESPECTRAL);
        mago.aplicarEstado(EstadoTemporal.ENVENENADO, 2);
        guerrero.aplicarEstado(EstadoTemporal.BENDICION, 2);
        verdugo.aplicarEstado(EstadoTemporal.PROTECCION_50, 2);
        verdugo.aplicarEstado(EstadoTemporal.CARGA_ONDA_RUNICA, 1);
        verdugo.marcarObjetivo(guerrero.getId());
        var combate = new Combate(List.of(mago, guerrero), List.of(verdugo), azarFijo(99));
        combate.usarConsumible(combate.getTurno(), mago.getId(), CatalogoObjetos.pergamino("pergamino_regresion"), null);

        assertEquals(300, mago.getPvActuales());
        assertTrue(mago.getEstados().isEmpty());
        assertTrue(guerrero.getEstados().isEmpty());
        assertTrue(verdugo.getEstados().isEmpty());
        assertNull(verdugo.getObjetivoMarcado());
    }

    @Test
    void curacionRespetaMaximoYRechazaEnemigos() {
        var sanador = CatalogoHeroes.crearHeroe(SANADOR);
        var rival = rival(100, 14, 0, 0, 12, 0);
        var combate = new Combate(List.of(sanador), List.of(rival), azar(99, 99));

        actuar(combate, rival, "ataque_basico", sanador);
        assertThrows(IllegalArgumentException.class, () -> actuar(combate, sanador, "curacion", rival));
        actuar(combate, sanador, "curacion", sanador);

        assertEquals(90, sanador.getPvActuales());
        assertEquals(20, combate.getHistorial().getLast().curacion());
        assertEquals(82, sanador.getPmActuales());
    }

    @Test
    void ralentizacionAlteraSiguienteCicloYPersisteHastaQueActuaElObjetivo() {
        var arquero = CatalogoHeroes.crearHeroe(ARQUERO);
        var rival = rival(100, 1, 10, 0, 16, 0);
        var lento = rival(100, 1, 10, 0, 2, 0);
        var combate = new Combate(List.of(arquero), List.of(rival, lento), azar(99, 99, 99, 99));

        actuar(combate, rival, "defender", null);
        actuar(combate, arquero, "flecha_perforante", rival);
        actuar(combate, lento, "defender", null);

        assertEquals(List.of(arquero, rival, lento), combate.getOrdenActuacion());
        assertEquals(12, rival.getVelocidadEfectiva());
        actuar(combate, arquero, "flecha_perforante", lento);
        assertEquals(1, lento.getVelocidadEfectiva());
        assertEquals(1, lento.getEstados().get(EstadoTemporal.RALENTIZACION));

        actuar(combate, rival, "defender", null);
        assertEquals(16, rival.getVelocidadEfectiva());
        actuar(combate, lento, "defender", null);
        assertEquals(List.of(rival, arquero, lento), combate.getOrdenActuacion());
    }

    @Test
    void rechazaAccionRepetidaHabilidadAjenaYFaltaDeMagia() {
        var heroe = new Heroe(MAGO, new EstadisticasBase(75, 9, 4, 5, 18, 14, 9, 5, 5));
        var rival = rival(100, 1, 0, 0, 9, 0);
        var combate = new Combate(List.of(heroe), List.of(rival), azar(99, 99));
        var fuego = new AccionCombate(1, heroe.getId(), "bola_fuego", rival.getId());

        assertThrows(IllegalArgumentException.class, () -> actuar(combate, rival, "defender", null));
        assertThrows(IllegalArgumentException.class, () -> actuar(combate, heroe, "curacion", heroe));
        combate.ejecutar(fuego);
        actuar(combate, rival, "defender", null);
        assertThrows(IllegalArgumentException.class, () -> combate.ejecutar(fuego));
        assertThrows(IllegalArgumentException.class, () -> actuar(combate, heroe, "bola_fuego", rival));
        assertEquals(List.of("ataque_basico", "defender"),
                combate.getHabilidadesDisponibles().stream().map(Habilidad::id).toList());
        assertEquals(2, combate.getHistorial().size());
        assertEquals(3, combate.getTurno());
    }

    @Test
    void pasivasElementalesReducenElDanioYElDragonDeEscarchaEsInmune() {
        var mago = new Heroe(MAGO, new EstadisticasBase(150, 100, 4, 5, 30, 8, 20, 5, 0));
        var golem = CatalogoEnemigos.crear(TipoEnemigo.GOLEM_RUNICO);
        var golemReferencia = new Combatiente(golem.getEstadisticasBase());
        int danioMagico = CalculoCombate.danio(mago, golemReferencia, CatalogoEnemigos.BOLA_FUEGO, false);
        assertEquals(Math.round(danioMagico * 0.8),
                CalculoCombate.danio(mago, golem, CatalogoEnemigos.BOLA_FUEGO, false));
        int danioPergamino = CalculoCombate.danioPergamino(mago, golemReferencia, 100, false);
        assertEquals(Math.round(danioPergamino * 0.8),
                CalculoCombate.danioPergamino(mago, golem, 100, false));

        var dragon = CatalogoEnemigos.crear(TipoEnemigo.DRAGON_ESCARCHA);
        var dragonReferencia = new Combatiente(dragon.getEstadisticasBase());
        int danioHielo = CalculoCombate.danio(mago, dragonReferencia, CatalogoEnemigos.LANZA_HIELO, false);
        assertEquals(Math.round(danioHielo * 0.8),
                CalculoCombate.danio(mago, dragon, CatalogoEnemigos.LANZA_HIELO, false));
        int danioPergaminoHielo = CalculoCombate.danioPergamino(mago, dragonReferencia, 100, false, true);
        assertEquals(Math.round(danioPergaminoHielo * 0.8),
                CalculoCombate.danioPergamino(mago, dragon, 100, false, true));
        dragon.aplicarEstado(EstadoTemporal.ESCARCHA, 2);
        assertFalse(dragon.tieneEstado(EstadoTemporal.ESCARCHA));
    }

    @Test
    void guivernoInfligeMasDanioDirectoAlHeroeEnvenenado() {
        var guiverno = CatalogoEnemigos.crear(TipoEnemigo.GUIVERNO);
        var heroe = new Heroe(ARQUERO, new EstadisticasBase(300, 30, 20, 10, 5, 8, 10, 5, 0));
        int danioNormal = CalculoCombate.danio(guiverno, heroe, CatalogoEnemigos.GARRA, false);
        heroe.aplicarEstado(EstadoTemporal.ENVENENADO, 2);

        assertEquals(Math.round(danioNormal * 1.15),
                CalculoCombate.danio(guiverno, heroe, CatalogoEnemigos.GARRA, false));
    }

    @Test
    void esqueletoEsInmuneAlEstadoYDanioPeriodicoDeVeneno() {
        var heroe = new Heroe(GUERRERO, new EstadisticasBase(300, 20, 15, 15, 3, 8, 20, 5, 0));
        var esqueleto = new Enemigo(TipoEnemigo.ESQUELETO,
                new EstadisticasBase(200, 20, 12, 10, 0, 5, 7, 5, 5));
        esqueleto.aplicarEstado(EstadoTemporal.ENVENENADO, 2);
        assertFalse(esqueleto.tieneEstado(EstadoTemporal.ENVENENADO));
        var combate = new Combate(List.of(heroe), List.of(esqueleto), azarFijo(99));

        actuar(combate, heroe, "defender", null);

        assertEquals(200, esqueleto.getPvActuales());
        assertTrue(combate.getHistorial().stream()
                .noneMatch(evento -> evento.actor().equals(esqueleto.getId())
                        && evento.habilidad().equals(EstadoTemporal.ENVENENADO.eventoDanio())));
    }

    @Test
    void ogroReduceElPrimerGolpeDirectoYRenuevaLaProteccionTrasSuTurno() {
        var heroe = new Heroe(GUERRERO, new EstadisticasBase(1000, 30, 20, 0, 0, 0, 20, 0, 0, 0));
        var ogro = CatalogoEnemigos.crear(TipoEnemigo.OGRO);
        var combate = new Combate(List.of(heroe), List.of(ogro), azarFijo(99));
        int danioBase = CalculoCombate.danio(heroe, ogro, CatalogoHabilidades.ATAQUE_BASICO, false);

        actuar(combate, heroe, "ataque_basico", ogro);
        actuar(combate, heroe, "ataque_basico", ogro);

        var golpes = combate.getHistorial().stream()
                .filter(evento -> evento.actor().equals(heroe.getId()) && evento.habilidad().equals("ataque_basico"))
                .toList();
        assertEquals(Math.round(danioBase * 0.8), golpes.get(0).danio());
        assertEquals(Math.round(danioBase * 0.8), golpes.get(1).danio());
    }

    private static Combatiente rival(int pv, int fuerza, int defensa, int resistencia, int velocidad, int esquiva) {
        return new Combatiente(new EstadisticasBase(pv, 0, fuerza, defensa, 0, resistencia, velocidad, 0, esquiva));
    }

    private static void actuar(Combate combate, Combatiente actor, String habilidad, Combatiente objetivo) {
        combate.ejecutar(new AccionCombate(combate.getTurno(), actor.getId(), habilidad,
                objetivo == null ? null : objetivo.getId()));
    }

    private static RandomGenerator azar(Integer... tiradas) {
        var pendientes = new ArrayDeque<>(List.of(tiradas));
        return new RandomGenerator() {
            @Override
            public int nextInt(int limite) {
                assertEquals(100, limite);
                return pendientes.removeFirst();
            }

            @Override
            public long nextLong() {
                throw new AssertionError("El combate usa tiradas porcentuales");
            }
        };
    }

    private static RandomGenerator azarFijo(int tirada) {
        return new RandomGenerator() {
            @Override
            public int nextInt(int limite) {
                return Math.min(tirada, limite - 1);
            }

            @Override
            public long nextLong() {
                throw new AssertionError("El combate usa tiradas porcentuales");
            }
        };
    }
}
