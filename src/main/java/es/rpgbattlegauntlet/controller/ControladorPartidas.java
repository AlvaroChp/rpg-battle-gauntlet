package es.rpgbattlegauntlet.controller;

import es.rpgbattlegauntlet.config.CatalogoHeroes;
import es.rpgbattlegauntlet.config.CatalogoEnemigos;
import es.rpgbattlegauntlet.config.CatalogoEncuentros;
import es.rpgbattlegauntlet.config.CatalogoObjetos;
import es.rpgbattlegauntlet.config.Equilibrio;
import es.rpgbattlegauntlet.algorithm.GeneradorBotin;
import es.rpgbattlegauntlet.algorithm.InteligenciaEnemiga;
import es.rpgbattlegauntlet.dto.PeticionPartida;
import es.rpgbattlegauntlet.dto.VistaPartida;
import es.rpgbattlegauntlet.enums.ClaseHeroe;
import es.rpgbattlegauntlet.enums.Dificultad;
import es.rpgbattlegauntlet.enums.TipoEnemigo;
import es.rpgbattlegauntlet.model.EstadisticasBase;
import es.rpgbattlegauntlet.model.EventoCombate;
import es.rpgbattlegauntlet.model.Enemigo;
import es.rpgbattlegauntlet.model.Habilidad;
import es.rpgbattlegauntlet.model.Objeto;
import es.rpgbattlegauntlet.service.GestorPartidas;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/partidas")
public class ControladorPartidas {

    private final GestorPartidas gestor;

    public ControladorPartidas(GestorPartidas gestor) {
        this.gestor = gestor;
    }

    public record Perfil(ClaseHeroe clase, EstadisticasBase base, List<Objeto> equipoInicial, Objeto regaloInicial, boolean soloPruebas) {}
    public record PasivaEnemigo(String nombre, String descripcion) {}
    public record FichaEnemigo(TipoEnemigo tipo, EstadisticasBase base, Map<Dificultad, Integer> pvPorDificultad, List<Habilidad> habilidades,
                               GeneradorBotin.BotinPosible botin, int penetracionFiloFantasma, List<PasivaEnemigo> pasivas) {}

    @GetMapping("/bestiario")
    public List<FichaEnemigo> bestiario() {
        return Arrays.stream(TipoEnemigo.values()).map(tipo -> {
            var enemigo = CatalogoEnemigos.crear(tipo);
            var base = enemigo.getEstadisticasBase();
            var pv = new EnumMap<Dificultad, Integer>(Dificultad.class);
            for (var dificultad : List.of(Dificultad.FACIL, Dificultad.DIFICIL, Dificultad.EXPERTO)) {
                if (CatalogoEncuentros.apareceEn(tipo, dificultad)) {
                    pv.put(dificultad, dificultad.vidaEnemiga(base.pvMaximos()));
                }
            }
            return new FichaEnemigo(tipo, base, pv, InteligenciaEnemiga.habilidadesBestiario(enemigo),
                    GeneradorBotin.consultar(tipo), enemigo.getPenetracionFiloFantasma(), pasivas(enemigo));
        }).toList();
    }

    private static List<PasivaEnemigo> pasivas(Enemigo enemigo) {
        List<PasivaEnemigo> pasivas = switch (enemigo.getTipo()) {
            case CABALLERO_OSCURO -> List.of(new PasivaEnemigo("Furia maldita",
                    "Aumenta gradualmente el daño físico según los PV perdidos, hasta un "
                            + enemigo.getBonoMaximoFuriaMaldita() + " %."));
            case ESQUELETO -> List.of(new PasivaEnemigo("Huesos inertes",
                    "Es inmune al veneno y al daño periódico que provoca."));
            case OGRO -> List.of(new PasivaEnemigo("Piel curtida",
                    "El primer golpe directo que recibe entre turnos inflige un "
                            + Equilibrio.REDUCCION_PRIMER_GOLPE_OGRO + " % menos de daño; la protección se renueva tras su turno."));
            case GOLEM_RUNICO -> List.of(new PasivaEnemigo("Antimagia rúnica",
                    "Reduce un " + Equilibrio.REDUCCION_MAGIA_GOLEM_RUNICO + " % el daño mágico recibido."));
            case VERDUGO_ESPECTRAL -> List.of(new PasivaEnemigo("Filo fantasma",
                    "Sus ataques directos ignoran el " + enemigo.getPenetracionFiloFantasma()
                            + " % de la DEF o la RES del objetivo."));
            case GUIVERNO -> List.of(new PasivaEnemigo("Cazador ponzoñoso",
                    "Inflige un " + Equilibrio.BONO_DANIO_GUIVERNO_HEROE_ENVENENADO
                            + " % más de daño directo a héroes envenenados."));
            case DRAGON_ESCARCHA -> List.of(new PasivaEnemigo("Corazón glacial",
                    "Reduce un " + Equilibrio.REDUCCION_HIELO_DRAGON_ESCARCHA
                            + " % el daño de hielo y es inmune a Escarcha."));
            default -> List.of();
        };
        if (!enemigo.getTipo().inmuneAQuemadura()) return pasivas;
        var conInmunidad = new java.util.ArrayList<>(pasivas);
        int resistenciaFuego = enemigo.getResistenciaFuego();
        String descripcion = "No puede sufrir el estado Quemadura.";
        if (resistenciaFuego > 0) descripcion += " Recibe un " + resistenciaFuego + " % menos de daño de fuego.";
        conInmunidad.add(new PasivaEnemigo("Inmunidad a Quemadura", descripcion));
        return List.copyOf(conInmunidad);
    }

    @GetMapping("/clases")
    public List<Perfil> clases() {
        return Arrays.stream(ClaseHeroe.values())
                .map(clase -> new Perfil(clase, CatalogoHeroes.crearHeroe(clase).getEstadisticasBase(),
                        CatalogoObjetos.inicial(clase), CatalogoObjetos.regaloInicial(clase), clase.soloPruebas())).toList();
    }

    @PostMapping
    public ResponseEntity<VistaPartida> crear() {
        return creada(gestor.crear());
    }

    @PostMapping("/devorador-de-reyes")
    public ResponseEntity<VistaPartida> crearDevoradorDeReyes() {
        return creada(gestor.crearDevoradorDeReyes());
    }

    private static ResponseEntity<VistaPartida> creada(VistaPartida partida) {
        return ResponseEntity.created(URI.create("/api/partidas/" + partida.id())).body(partida);
    }

    @GetMapping("/{id}")
    public VistaPartida consultar(@PathVariable UUID id) {
        return gestor.consultar(id);
    }

    @GetMapping("/{id}/historial")
    public List<EventoCombate> historial(@PathVariable UUID id) {
        return gestor.consultar(id).historial();
    }

    @PostMapping("/{id}/{operacion}")
    public VistaPartida ejecutar(@PathVariable UUID id, @PathVariable String operacion, @RequestBody PeticionPartida peticion) {
        return gestor.ejecutar(id, operacion, peticion);
    }
}
