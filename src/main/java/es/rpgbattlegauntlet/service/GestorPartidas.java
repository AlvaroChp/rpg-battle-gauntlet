package es.rpgbattlegauntlet.service;

import es.rpgbattlegauntlet.dto.PeticionPartida;
import es.rpgbattlegauntlet.dto.VistaPartida;
import es.rpgbattlegauntlet.enums.RanuraEquipo;
import es.rpgbattlegauntlet.enums.Dificultad;
import es.rpgbattlegauntlet.exception.PartidaNoEncontrada;
import es.rpgbattlegauntlet.model.AccionCombate;
import es.rpgbattlegauntlet.model.Partida;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class GestorPartidas {

    private static final class Sesion {
        private final Partida partida;
        private long version;
        private boolean cerrada;

        private Sesion(Partida partida) {
            this.partida = partida;
        }
    }

    private final Map<UUID, Sesion> sesiones = new ConcurrentHashMap<>();

    public VistaPartida crear() {
        return registrar(new Partida());
    }

    public VistaPartida crearDevoradorDeReyes() {
        return registrar(Partida.iniciarDevoradorDeReyes());
    }

    private VistaPartida registrar(Partida partida) {
        Sesion sesion = new Sesion(partida);
        synchronized (sesion) {
            sesiones.put(sesion.partida.getId(), sesion);
            return VistaPartida.de(sesion.partida, sesion.version);
        }
    }

    public VistaPartida consultar(UUID id) {
        Sesion sesion = buscar(id);
        synchronized (sesion) {
            exigirAbierta(sesion);
            return VistaPartida.de(sesion.partida, sesion.version);
        }
    }

    public VistaPartida ejecutar(UUID id, String operacion, PeticionPartida peticion) {
        Sesion sesion = buscar(id);
        synchronized (sesion) {
            exigirAbierta(sesion);
            if (peticion.version() == null) {
                throw new IllegalArgumentException("Debes indicar la versión actual de la partida");
            }
            if (peticion.version() != sesion.version) {
                throw new IllegalStateException("La partida ha cambiado. Actualiza el estado e inténtalo de nuevo");
            }
            Partida partida = sesion.partida;
            if (partida.esDevoradorDeReyes() && !java.util.Set.of("reiniciar", "avanzar", "accion").contains(operacion)) {
                throw new IllegalArgumentException("Esa operación no está disponible en Devorador de Reyes");
            }
            switch (operacion) {
                case "reiniciar" -> {
                    sesion.cerrada = true;
                    sesiones.remove(id, sesion);
                    return partida.esDevoradorDeReyes() ? crearDevoradorDeReyes() : crear();
                }
                case "seleccion" -> partida.seleccionarHeroes(peticion.clases(), peticion.dificultad());
                case "desbloquear-gabriel" -> partida.desbloquearGabriel(peticion.teclas());
                case "preparar" -> partida.prepararCampamento(Objects.requireNonNullElse(peticion.dificultad(), Dificultad.FACIL),
                        peticion.ronda() == 0 ? 1 : peticion.ronda());
                case "iniciar" -> partida.iniciarCombate(Objects.requireNonNullElse(peticion.dificultad(), Dificultad.FACIL),
                        peticion.ronda() == 0 ? 1 : peticion.ronda());
                case "avanzar" -> partida.avanzarRonda(peticion.ronda());
                case "accion" -> partida.actuar(new AccionCombate(peticion.turno(), peticion.actor(),
                        peticion.habilidad(), peticion.objetivo()));
                case "recoger" -> partida.recoger(peticion.objeto());
                case "equipar" -> partida.equipar(peticion.actor(), peticion.objeto(), peticion.ranura());
                case "desequipar" -> partida.desequipar(peticion.actor(), ranuraDesequipar(peticion));
                case "comprar" -> partida.comprar(peticion.codigo(), peticion.objeto());
                case "vender" -> partida.vender(peticion.objeto());
                case "consumir" -> partida.usarConsumible(peticion.turno(), peticion.actor(), peticion.objeto(), peticion.objetivo());
                case "atributos" -> partida.invertir(peticion.actor(), peticion.atributo(), peticion.cantidad());
                default -> throw new IllegalArgumentException("Operación desconocida");
            }
            sesion.version++;
            return VistaPartida.de(partida, sesion.version);
        }
    }

    private RanuraEquipo ranuraDesequipar(PeticionPartida peticion) {
        if (peticion.ranura() != null || peticion.categoria() == null) {
            return peticion.ranura();
        }
        return switch (peticion.categoria()) {
            case ARMAS -> RanuraEquipo.ARMAS;
            case ARMADURAS -> RanuraEquipo.ARMADURAS;
            default -> throw new IllegalArgumentException("Ranura de equipo inválida");
        };
    }

    private Sesion buscar(UUID id) {
        Sesion sesion = sesiones.get(id);
        if (sesion == null) {
            throw new PartidaNoEncontrada();
        }
        return sesion;
    }

    private void exigirAbierta(Sesion sesion) {
        if (sesion.cerrada) {
            throw new PartidaNoEncontrada();
        }
    }
}
