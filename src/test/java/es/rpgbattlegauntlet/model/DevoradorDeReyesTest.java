package es.rpgbattlegauntlet.model;

import es.rpgbattlegauntlet.enums.EstadoPartida;
import es.rpgbattlegauntlet.enums.EstadoTemporal;
import es.rpgbattlegauntlet.enums.TipoObjetivo;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class DevoradorDeReyesTest {

    @Test
    void azrathPuedePrepararIncendioDeCenizaDesdeSuPrimerTurno() {
        var partida = Partida.iniciarDevoradorDeReyes(new Random(4));
        var combate = partida.getCombate();
        var azrath = combate.getEnemigos().getFirst();
        assertTrue(azrath.getPvActuales() * 100L > azrath.getEstadisticasBase().pvMaximos() * 35L);
        partida.actuar(new AccionCombate(combate.getTurno(), azrath.getId(), "preparar_incendio_ceniza", azrath.getId()));
        partida.actuar(new AccionCombate(combate.getTurno(), azrath.getId(), "incendio_ceniza", null));
        assertEquals(EstadoPartida.ENTRE_COMBATES, partida.getEstado());
    }

    @Test
    void elMismoGrupoGanaExperienciaCompraEquipoYRegresaTrasPerder() {
        var partida = Partida.iniciarDevoradorDeReyes(new Random(4));
        var grupo = partida.getEquipo();
        var equipoInicial = grupo.stream().map(Heroe::getEquipo).toList();
        grupo.getFirst().aplicarEstado(EstadoTemporal.QUEMADO, 2);
        assertEquals(3, grupo.stream().map(Heroe::getClase).distinct().count());
        assertEquals(0, partida.getTotalRondas());
        assertThrows(IllegalStateException.class, () -> partida.avanzarRonda(1));

        for (int turno = 0; turno < 30 && partida.getEstado() == EstadoPartida.COMBATE; turno++) {
            var combate = partida.getCombate();
            var azrath = combate.getEnemigos().getFirst();
            assertSame(azrath, combate.getOrdenActuacion().getFirst());
            var habilidad = combate.getHabilidadesDisponibles().stream()
                    .filter(h -> h.id().equals("aliento_fuego")).findFirst()
                    .orElseGet(() -> combate.getHabilidadesDisponibles().stream()
                            .filter(h -> h.id().equals("garra")).findFirst().orElseThrow());
            var objetivo = grupo.stream().filter(Heroe::estaVivo).findFirst().orElseThrow();
            partida.actuar(new AccionCombate(combate.getTurno(), azrath.getId(), habilidad.id(),
                    habilidad.objetivo() == TipoObjetivo.ENEMIGO ? objetivo.getId() : null));
        }

        assertEquals(EstadoPartida.ENTRE_COMBATES, partida.getEstado());
        assertTrue(partida.getHistorial().stream().anyMatch(evento -> evento.objetivo().equals(grupo.getFirst().getId())
                && evento.cambioEstados() != null && evento.cambioEstados().antes().containsKey(EstadoTemporal.QUEMADO)
                && evento.cambioEstados().despues().isEmpty()));
        assertTrue(partida.getRecompensa().experiencia() > 0);
        assertTrue(grupo.stream().allMatch(heroe -> heroe.getNivel() == 2));
        int oro = partida.getOro();
        partida.avanzarRonda(1);
        assertEquals(2, partida.getRonda());
        assertEquals(grupo, partida.getEquipo());
        assertTrue(grupo.stream().allMatch(Heroe::estaVivo));
        assertNotEquals(equipoInicial, grupo.stream().map(Heroe::getEquipo).toList());
        assertTrue(partida.getOro() < oro);
        assertThrows(IllegalStateException.class, () -> partida.avanzarRonda(1));
    }

    @Test
    void losHeroesSeFortalecenEnCadaAsedioHastaRecuperarSusAtributos() {
        var partida = Partida.iniciarDevoradorDeReyes(new Random(4));
        var grupo = partida.getEquipo();
        int pvPrevios = 0;
        for (int ronda = 1; ronda < 5; ronda++) {
            int pv = grupo.stream().mapToInt(heroe -> heroe.getEstadisticasBase().pvMaximos()).sum();
            assertTrue(pv > pvPrevios);
            pvPrevios = pv;
            var combate = partida.getCombate();
            var azrath = combate.getEnemigos().getFirst();
            for (int turno = 0; turno < 20 && partida.getEstado() == EstadoPartida.COMBATE; turno++) {
                var objetivo = grupo.stream().filter(Heroe::estaVivo).findFirst().orElseThrow();
                boolean fuego = azrath.getPmActuales() >= 20;
                partida.actuar(new AccionCombate(combate.getTurno(), azrath.getId(),
                        fuego ? "aliento_fuego" : "garra", fuego ? null : objetivo.getId()));
            }
            assertEquals(EstadoPartida.ENTRE_COMBATES, partida.getEstado());
            partida.avanzarRonda(ronda);
        }
        assertEquals(5, partida.getRonda());
        assertTrue(grupo.stream().mapToInt(heroe -> heroe.getEstadisticasBase().pvMaximos()).sum() > pvPrevios);
        assertTrue(grupo.stream().allMatch(heroe -> heroe.getPvActuales() > 1
                && heroe.getEstadisticasBase().defensa() > 0
                && heroe.getNivel() > 1));
    }

    @Test
    void elAsedioTerminaCuandoAzrathCae() {
        var partida = Partida.iniciarDevoradorDeReyes(new Random(4));
        var combate = partida.getCombate();
        var azrath = combate.getEnemigos().getFirst();
        for (int turno = 0; turno < 300 && partida.getEstado() == EstadoPartida.COMBATE; turno++) {
            partida.actuar(new AccionCombate(combate.getTurno(), azrath.getId(), "defender", azrath.getId()));
        }
        assertEquals(EstadoPartida.DERROTA, partida.getEstado());
        assertTrue(partida.getHistorial().stream().noneMatch(evento -> evento.habilidad().startsWith("dialogo_")));
        assertThrows(IllegalStateException.class, () -> partida.avanzarRonda(1));
    }
}
