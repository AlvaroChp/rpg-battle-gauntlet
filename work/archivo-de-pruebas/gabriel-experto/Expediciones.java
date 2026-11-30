package es.rpgbattlegauntlet.model;

import es.rpgbattlegauntlet.algorithm.CalculoCombate;
import es.rpgbattlegauntlet.config.CatalogoEnemigos;
import es.rpgbattlegauntlet.enums.*;
import java.util.*;
import static es.rpgbattlegauntlet.enums.Atributo.*;
import static es.rpgbattlegauntlet.enums.ClaseHeroe.*;
import static es.rpgbattlegauntlet.enums.TipoEfecto.*;
import static es.rpgbattlegauntlet.enums.TipoObjetivo.*;

public class Expediciones {
    record Plan(double res, double defensa, int vida, int reserva, double prudencia, boolean robo, int reservaFinal, String cambio) {}
    record Result(int ronda, EstadoPartida estado, int supervivientes, int oro, int loot, int compras,
                  int acciones, int pc, int pv, String causa, String equipo, boolean traslado, int bajas,
                  String ultimaBaja, int consumibles, int pergaminos) {}
    record Jugada(String id, Objeto objeto, Combatiente objetivo, double valor) {}
    record Compra(Oferta oferta, Heroe heroe, double ganancia) {}
    static final String DRAGON = "pergamino_requiem_dragon";
    static final String ROJA = "pocion_roja", VERDE = "pocion_verde", AZUL = "pocion_azul", DORADA = "pocion_revitalizacion";
    static final String PROTEC = "pergamino_proteccion";
    static final Plan BASE = new Plan(1.35, 1.0, 230, 80, 1.0, true, 800, "base");

    static Plan adaptar(Plan anterior, Result resultado, int intento, boolean picaro) {
        if (resultado.estado() == EstadoPartida.VICTORIA && resultado.traslado()) {
            return new Plan(anterior.res(), anterior.defensa(), anterior.vida() + (resultado.supervivientes() < 3 ? 18 : 0),
                    anterior.reserva(), anterior.prudencia() + (resultado.bajas() > 0 ? .12 : -.06), anterior.robo(), 600,
                    resultado.bajas() > 0 ? "victoria previa: proteger a los héroes que cayeron" : "victoria previa: gastar menos turnos en curas de escaso impacto");
        }
        if (resultado.ronda() >= 14 && !resultado.traslado() && resultado.oro() < 600) {
            return new Plan(anterior.res(), anterior.defensa(), anterior.vida() + 12, anterior.reserva() + 15,
                    anterior.prudencia(), picaro, 600, "priorizar el ahorro de 600 MO y robar suministros cuando sea seguro");
        }
        if (resultado.ronda() >= 15 || resultado.ultimaBaja().matches(".*(fuego|aliento|ruptura|onda_runica|nube|lanza_hielo).*")) {
            return new Plan(anterior.res() + .75, anterior.defensa(), anterior.vida() + 30,
                    anterior.reserva() + 30, anterior.prudencia() + .15, picaro, 600,
                    "priorizar RES, más PV y curación contra magia y ataques de área");
        }
        return new Plan(anterior.res() + .15, anterior.defensa() + .50, anterior.vida() + 36,
                anterior.reserva() + 30, anterior.prudencia() + .18, picaro && intento >= 3, 600,
                "subir PV y DEF antes y reservar más oro y curas para evitar " + resultado.ultimaBaja());
    }

    static int loot, compras, acciones, bajas, consumibles, pergaminos;
    static String ultimaBaja;
    static boolean traslado;
    static void mainRun() {
        var clases = ClaseHeroe.values();
        for (int a=0;a<clases.length;a++) for(int b=a+1;b<clases.length;b++) for(int c=b+1;c<clases.length;c++) {
            var equipo = List.of(clases[a], clases[b], clases[c]);
            var plan = BASE;
            for (int n=1;n<=3;n++) {
                Result r = jugar(equipo, plan, 8447L);
                System.out.printf(Locale.ROOT,
                        "RESULT|%s|%d|%d|%s|%d|%d|%d|%d|%d|%d|%d|%s|%s|%s|%s|%d|%s|%d|%d%n",
                        equipo, n, r.ronda(), r.estado(), r.supervivientes(), r.oro(), r.loot(), r.compras(), r.acciones(),
                        r.pc(), r.pv(), r.causa(), plan.cambio(), r.equipo(), r.traslado(), r.bajas(), r.ultimaBaja(),
                        r.consumibles(), r.pergaminos());
                plan = adaptar(plan, r, n+1, equipo.contains(PICARO));
            }
        }
    }

    static String variante;
    static int danioGabriel, danioEquipo, tirosGabriel, esquivasGabriel;
    static boolean caster(Heroe h) { return h.getClase() == MAGO || h.getClase() == SANADOR; }
    static int maxPV(Heroe h) {return h.getEstadisticasBase().pvMaximos();}
    static int faltaPV(Heroe h) {return maxPV(h)-h.getPvActuales();}
    static int faltaPC(Heroe h) {return h.getEstadisticasBase().pmMaximos()-h.getPmActuales();}
    static int cuenta(Partida p, String codigo) {return (int)p.getInventario().stream().filter(x->x.codigo().equals(codigo)).count();}
    static boolean tieneOferta(Partida p, String codigo) {
        return p.getOfertas().stream().anyMatch(x -> x.objeto().codigo().equals(codigo) && x.objeto().id()==null
                && !Objects.equals(x.existencias(),0) && x.precio() <= p.getOro());
    }
    static boolean compra(Partida p, String codigo) {
        if (!tieneOferta(p,codigo)) return false;
        p.comprar(codigo,null); compras++; return true;
    }
    static Objeto objeto(Partida p,String codigo) { return p.getInventario().stream().filter(x->x.codigo().equals(codigo)).findFirst().orElse(null);}
    static void consumir(Partida p, Heroe h, Objeto o, Combatiente objetivo) {
        p.usarConsumible(p.getCombate() == null ? 0 : p.getCombate().getTurno(), h.getId(), o.id(), objetivo==null?null:objetivo.getId());
        consumibles++;
        if (o.categoria() == Categoria.PERGAMINOS) pergaminos++;
    }

    static double pieza(Heroe h, Objeto o, Plan plan, int ronda) {
        if(o==null) return 0;
        var b=o.bonificaciones();
        double escudos = o.ranura()==RanuraEquipo.ESCUDO && o.codigo().equals("escudo_magico") ? 6 : 0;
        boolean hechicero = caster(h);
        double armas = o.ranura()==RanuraEquipo.ARMAS
                ? (o.habilidad().potencia()*.23 - o.habilidad().costePm()*.28 + (o.habilidad().objetivo()==ENEMIGOS?4:0)
                   + (o.isFiloFantasma()?12:0) + o.getBonoDanioContraDragones()*(ronda>=13?.35:.10)
                   - (o.dosManos() && !hechicero && h.getClase()!=ARQUERO ? (h.getEquipo().containsKey(RanuraEquipo.ESCUDO)?5:1):0))
                : 0;
        return b.defensa()*plan.defensa()+b.resistencia()*plan.res()*(ronda>=14?1.25:1.0)
                + b.velocidad()*.70 + b.esquiva()*.58 + b.critico()*.32
                + b.fuerza()*(hechicero?.4:2.25) + b.inteligencia()*(hechicero?1.65:.70)
                + b.potenciaMagica()*(hechicero?1.5:.55)
                + o.getResistenciaFuego()*(ronda>=13?.26:.09) + (o.isInmuneEscarcha() && ronda>=16?6:0)
                + o.getBonoRobo()*(plan.robo()?.35:.1) + escudos + armas;
    }

    static boolean viable(Heroe h, Objeto o) {
        if (h.getClase() == FORASTERO && o.ranura() == RanuraEquipo.ARMAS) return false;
        if(!o.categoria().esEquipo() || !o.cumpleRequisitos(h)) return false;
        if(o.ranura()!=RanuraEquipo.ESCUDO) return true;
        var arma=h.getEquipo().get(RanuraEquipo.ARMAS);
        return arma!=null && !arma.dosManos();
    }
    static double mejora(Heroe h, Objeto o, Plan plan, int ronda) {
        return pieza(h,o,plan,ronda)-pieza(h,h.getEquipo().get(o.ranura()),plan,ronda);
    }
    static void equiparInventario(Partida p,Plan plan,int ronda) {
        for(int i=0;i<40;i++) {
            var mejor = p.getInventario().stream().flatMap(o -> p.getEquipo().stream().filter(h->viable(h,o))
                    .map(h->new Compra(new Oferta(o,0,null,null),h,mejora(h,o,plan,ronda))))
                    .filter(x->x.ganancia()>0.75).max(Comparator.comparingDouble(Compra::ganancia));
            if(mejor.isEmpty()) break;
            var m=mejor.get();
            p.equipar(m.heroe().getId(),m.oferta().objeto().id());
        }
    }
    static void invertir(Partida p, Heroe h, Atributo a, int n) {
        int pasos=Math.min(n,h.getPuntos()); if(pasos>0) p.invertir(h.getId(),a,pasos);
    }
    static int intel(Heroe h){return h.getEstadisticasBase().inteligencia();}
    static int fuerza(Heroe h){return h.getEstadisticasBase().fuerza();}

    static void campamento(Partida p,Plan plan,int ronda) {
        for(var drop:p.getBotin()) {p.recoger(drop.id());loot++;}
        var equipo=p.getEquipo();
        Heroe lector = equipo.stream().max(Comparator.comparingInt(h->intel(h)+(h.getClase()==MAGO?3:0))).orElseThrow();
        if(ronda>0) for(Heroe h:equipo) {
            boolean magia=caster(h);
            int objetivoPV = ronda <= 4 ? Math.min(plan.vida(), 130 + ronda*20)
                    : plan.vida() + Math.max(0,ronda-7)*7;
            if(faltaPV(h)>55 && maxPV(h)<objetivoPV+10) invertir(p,h,PV,Math.min(2,h.getPuntos()));
            if(h==lector && (caster(h) || ronda>=6)) {
                invertir(p,h,INT,Math.max(0,(ronda>=10?22:ronda>=5?16:14)-intel(h)));
            }
            if(magia && ronda>=4) invertir(p,h,INT,Math.max(0,16-intel(h)));
            if(!magia) invertir(p,h,FUE,Math.max(0,(ronda>=12?20:ronda>=7?18:ronda>=2?16:14)-fuerza(h)));
            if(maxPV(h)<objetivoPV) invertir(p,h,PV,(objetivoPV-maxPV(h)+11)/12);
            if(h.getClase()==SANADOR && faltaPC(h)>=35 && ronda>=9) invertir(p,h,PM,Math.min(2,h.getPuntos()));
            if(magia) {
                invertir(p,h,INT,Math.max(0,(ronda>=14?29:24)-intel(h)));
                invertir(p,h,RES,h.getPuntos());
            } else {
                if(ronda>=12) invertir(p,h,RES,Math.min(h.getPuntos(),(int)Math.ceil((plan.res()-1)*1.4)));
                invertir(p,h,FUE,h.getPuntos());
            }
        }
        equiparInventario(p,plan,ronda);
        for(var o:p.getInventario()) {
            if(!o.categoria().esEquipo()) continue;
            boolean futura=equipo.stream().anyMatch(h->o.getClasesCompatibles().isEmpty()||o.getClasesCompatibles().contains(h.getClase()))
                    && equipo.stream().anyMatch(h->(o.getClasesCompatibles().isEmpty()||o.getClasesCompatibles().contains(h.getClase()))
                    && fuerza(h)+3>=o.fuerzaMinima() && intel(h)+3>=o.inteligenciaMinima() && mejora(h,o,plan,ronda)>1.5);
            if(!futura && !o.isNoVendible()) p.vender(o.id());
        }
        if(ronda==14 && cuenta(p,DRAGON)==0) compra(p,DRAGON);
        int umbral = ronda==14 && cuenta(p,DRAGON)==0 ? 27 : ronda>=14 ? 42 : 55;
        for(Heroe h:equipo) {
            if(!h.estaVivo()) {
                if(cuenta(p,DORADA)>0 || compra(p,DORADA)) consumir(p,lector.estaVivo()?lector:equipo.stream().filter(Heroe::estaVivo).findFirst().orElseThrow(),objeto(p,DORADA),h);
            }
            while(h.estaVivo() && faltaPV(h)>=umbral) {
                String cod=faltaPC(h)>=26 && faltaPV(h)<=65 && (cuenta(p,AZUL)>0 || p.getOro()>=65) ? AZUL : ROJA;
                if(cuenta(p,cod)==0 && !compra(p,cod)) {
                    if(!cod.equals(ROJA) && (cuenta(p,ROJA)>0 || compra(p,ROJA))) cod=ROJA;
                    else break;
                }
                consumir(p,h,objeto(p,cod),h);
                if(cod.equals(ROJA)&&faltaPV(h)<umbral) break;
            }
            if(h.estaVivo() && (caster(h)?h.getPmActuales()<30:h.getPmActuales()<7)
                    && faltaPC(h)>=20 && (cuenta(p,VERDE)>0|| compra(p,VERDE))) consumir(p,h,objeto(p,VERDE),h);
        }
        int guardar = ronda>=10 && ronda<=13 ? Math.max(plan.reserva(),plan.reservaFinal()-(14-ronda)*185)
                : ronda>=14 ? plan.reserva()+25 : plan.reserva()+(ronda>=5?20:0);
        for(int i=0;i<10;i++) {
            var opcion=p.getOfertas().stream().filter(o->!Objects.equals(0,o.existencias())&&o.precio()<=p.getOro()-guardar)
                    .flatMap(o->equipo.stream().filter(h->h.estaVivo()&&viable(h,o.objeto()))
                    .map(h->new Compra(o,h,mejora(h,o.objeto(),plan,ronda))))
                    .filter(x->x.ganancia()>=2.5)
                    .max(Comparator.comparingDouble(x->x.ganancia()/Math.pow(x.oferta().precio()+45,.76)));
            if(opcion.isEmpty()) break;
            var o=opcion.get();
            var oferta=o.oferta();
            var codigo=oferta.objeto().codigo();
            if(oferta.objeto().id()==null) p.comprar(codigo,null);
            else p.comprar(null,oferta.objeto().id());
            compras++;
            var nuevo=p.getInventario().getLast();
            p.equipar(o.heroe().getId(),nuevo.id());
            equiparInventario(p,plan,ronda);
        }
        int rojas = ronda>=14 ? 4 : ronda>=7 ? 3 : 2;
        while(cuenta(p,ROJA)<rojas && (ronda<10||ronda>=14||p.getOro()>guardar+40) && compra(p,ROJA)) {}
        if(ronda>=9 && p.getOro()>guardar+80 && cuenta(p,DORADA)==0) compra(p,DORADA);
        if(ronda>=3 && p.getOro()>guardar+40 && cuenta(p,VERDE)==0) compra(p,VERDE);
        if(ronda>=11 && (ronda>=14 || p.getOro()>guardar+280) && intel(lector)>=16 && cuenta(p,PROTEC)==0) compra(p,PROTEC);
        if(ronda>=13 && p.getOro()>guardar+150 && intel(lector)>=19) {
            if(cuenta(p,"pergamino_tormenta")==0) compra(p,"pergamino_tormenta");
            if(cuenta(p,"pergamino_ventisca")==0) compra(p,"pergamino_ventisca");
        }
        if(ronda>=16 && p.getOro()>guardar+60 && intel(lector)>=22 && cuenta(p,"pergamino_meteorito")==0) compra(p,"pergamino_meteorito");
    }

    static double prioridad(Enemigo e, int n) {
        return n>1 ? switch(e.getTipo()) {
            case NIGROMANTE -> 1.52;
            case CHAMAN -> 1.45;
            case CABALLERO_OSCURO -> e.tienePocionRevitalizacion() ? 1.32 : .94;
            case GOBLIN_ARQUERO, DRACONIANO_BALLESTA -> 1.10;
            default -> 1;
        } : 1;
    }
    static int riesgo(Heroe h,List<Enemigo> rivales) {
        int max=0;
        for(Enemigo e:rivales) {
            var hs=es.rpgbattlegauntlet.algorithm.InteligenciaEnemiga.habilidadesBestiario(e);
            int estimado=hs.stream().filter(a->a.efecto()==DANIO_FISICO || a.efecto()==DANIO_MAGICO)
                    .filter(a->e.costeHabilidad(a)<=e.getPmActuales())
                    .filter(a-> !Set.of("ruptura_vinculo","incendio_ceniza","sentencia_espectral","furia_animal").contains(a.id())
                            || e.getEstados().keySet().stream().anyMatch(x->x.name().startsWith("CARGA_")) || e.getObjetivoMarcado()!=null)
                    .mapToInt(a->CalculoCombate.danio(e,h,a,false)).max().orElse(10);
            max=Math.max(max,estimado);
        }
        return max + (rivales.size()>1 ? (rivales.size()-1)*11 : 0);
    }
    static boolean amenazaArea(List<Enemigo> rivales) {
        return rivales.stream().anyMatch(e-> e.getEstados().keySet().stream().anyMatch(x->x.name().startsWith("CARGA_"))
                || e.getTipo()==TipoEnemigo.DIOS_DRAGON && e.getAccionesRealizadas()%3!=0
                || e.getTipo()==TipoEnemigo.DRAGON && e.getPmActuales()>=20
                || e.getTipo()==TipoEnemigo.DRAGON_ESCARCHA || e.getTipo()==TipoEnemigo.GUIVERNO);
    }
    static double ataqueValor(Heroe h, Enemigo e, double danio,int n) {
        return prioridad(e,n)*(Math.min(e.getPvActuales(),danio)*.58+(danio>=e.getPvActuales() ? 42 + Math.min(30,danio*.17):0));
    }
    static double curaValor(Heroe receptor, int cura, int riesgo, Plan plan) {
        int util=Math.min(cura,faltaPV(receptor)), pv=receptor.getPvActuales();
        double urgencia=Math.min(1.8, (riesgo+18.0)*plan.prudencia()/Math.max(1,pv));
        return util*(.43 + urgencia*.44) + (pv<riesgo*plan.prudencia() && pv+util>=riesgo*.77 ? 24 : 0);
    }
    static Jugada mejor(Jugada anterior, Jugada candidata) {return candidata.valor()>anterior.valor()?candidata:anterior;}
    static Jugada decidir(Partida p, Heroe h, Plan plan) {
        var combate=p.getCombate();
        var rivales=combate.getEnemigos().stream().filter(Combatiente::estaVivo).map(Enemigo.class::cast).toList();
        var vivos=p.getEquipo().stream().filter(Heroe::estaVivo).toList();
        var peligro=new HashMap<Heroe,Integer>();
        vivos.forEach(x->peligro.put(x,riesgo(x,rivales)));
        var drag=rivales.stream().filter(e->e.getTipo()==TipoEnemigo.DRAGON).findFirst().orElse(null);
        if(p.getRonda()==15 && drag!=null && objeto(p,DRAGON)!=null && objeto(p,DRAGON).cumpleRequisitos(h))
            return new Jugada(null,objeto(p,DRAGON),drag,100000);
        var habilidad=combate.getHabilidadesDisponibles();
        Jugada mejor=new Jugada("defender",null,null,-500);
        int n=rivales.size();
        for(var a:habilidad) {
            if(a.efecto()==DANIO_FISICO || a.efecto()==DANIO_MAGICO) {
                double pc=a.costePm()*(caster(h)? .74 : 1.08);
                double area=0;
                for(var e:rivales) {
                    int real=CalculoCombate.danio(h,e,a,false);
                    double acierto=a.efecto()==DANIO_MAGICO?1:1-Math.max(0,e.getEsquivaEfectiva()-a.precisionAdicional())/100.0;
                    double crit=a.efecto()==DANIO_MAGICO?0:.5*Math.min(1,(h.getEstadisticasBase().destreza()+h.getBonificaciones().critico()+a.criticoAdicional())/100.0);
                    double danio=real*(1+crit)*a.golpes();
                    double valor=ataqueValor(h,e,danio,n)*acierto;
                    if(a.estado()==EstadoTemporal.ENVENENADO && e.getTipo()!=TipoEnemigo.ESQUELETO) valor+=8*acierto;
                    if(a.estado()==EstadoTemporal.QUEMADO && !e.tieneEstado(EstadoTemporal.QUEMADO)) valor+=6;
                    if(a.estado()==EstadoTemporal.DEFENSA_DEBILITADA && !e.tieneEstado(EstadoTemporal.DEFENSA_DEBILITADA)) valor+=8;
                    if(p.getRonda()==15 && cuenta(p,DRAGON)>0) valor -= 85;
                    if(a.objetivo()==ENEMIGO) mejor=mejor(mejor,new Jugada(a.id(),null,e,valor-pc));
                    else area+=valor;
                }
                if(a.objetivo()==ENEMIGOS) mejor=mejor(mejor,new Jugada(a.id(),null,null,area-pc));
            }
            if(a.efecto()==CURACION) for(var x:vivos) if(faltaPV(x)>=24) {
                mejor=mejor(mejor,new Jugada(a.id(),null,x,curaValor(x,CalculoCombate.curacion(h,a),peligro.get(x),plan)-2));
            }
            if(a.id().equals("bendicion") && amenazaArea(rivales)) for(var x:vivos) {
                if(x.getPvActuales()>24 && x.getPvActuales()<peligro.get(x)*1.20 && !x.tieneEstado(EstadoTemporal.BENDICION)
                        && x.getReduccionDanio()<25)
                    mejor=mejor(mejor,new Jugada(a.id(),null,x,peligro.get(x)*.29));
            }
            if(a.id().equals("robar")) for(var e:rivales) if(combate.puedeSerRobado(e)) {
                double valor=0;
                if(p.getRonda()==15 && e==drag && cuenta(p,DRAGON)==0) valor=140;
                else if(e.tienePocionRevitalizacion()) valor= n>1 ? 57 : 27;
                else if(plan.robo() && (e.getTipo().name().startsWith("DRACONIANO_")|| e.getTipo()==TipoEnemigo.OGRO
                        || e.getTipo()==TipoEnemigo.ESQUELETO || e.getTipo()==TipoEnemigo.VERDUGO_ESPECTRAL)
                        && combate.objetosRobados(e.getId()).isEmpty() && vivos.stream().noneMatch(x->x.getPvActuales()<peligro.get(x)*.7)) valor=42;
                mejor=mejor(mejor,new Jugada(a.id(),null,e,valor*h.probabilidadRobo()/90.0));
            }
        }
        for(Objeto o:p.getInventario()) {
            var ef=o.efecto();
            if(ef==null || !o.cumpleRequisitos(h)) continue;
            switch(ef.tipo()) {
                case POCION -> {
                    for(var x:vivos) {
                        if(ef.cantidad()>0 && faltaPV(x)<18 && (ef.magia()==0 || faltaPC(x)<18)) continue;
                        if(ef.magia()>0 && faltaPC(x)<5 && ef.cantidad()==0) continue;
                        double valor=ef.cantidad()==0?0:curaValor(x,ef.cantidad(),peligro.get(x),plan);
                        if(ef.magia()>0 && x.getPmActuales() < (caster(x)?18:5) && faltaPC(x)>=18)
                            valor+=(caster(x)?31:10)*Math.min(1,faltaPC(x)/35.0);
                        if(ef.cantidad()==0&&ef.magia()>0 && faltaPC(x)<20) continue;
                        mejor=mejor(mejor,new Jugada(null,o,x,valor-12));
                    }
                }
                case CURACION,CURA_TOTAL -> {
                    int cura=ef.tipo()==TipoConsumible.CURA_TOTAL?Integer.MAX_VALUE:ef.cantidad();
                    if(ef.objetivo()==ALIADOS) {
                        double valor=vivos.stream().mapToDouble(x->faltaPV(x)>15?curaValor(x,cura,peligro.get(x),plan):0).sum();
                        mejor=mejor(mejor,new Jugada(null,o,null,valor-30));
                    } else for(var x:vivos) if(faltaPV(x)>25) {
                        mejor=mejor(mejor,new Jugada(null,o,x,curaValor(x,cura,peligro.get(x),plan)-18));
                    }
                }
                case REVITALIZACION -> {
                    for(var x:p.getEquipo()) if(!x.estaVivo() && riesgo(x,rivales)<maxPV(x)*.70)
                        mejor=mejor(mejor,new Jugada(null,o,x,(maxPV(x)*.22)+42));
                }
                case PROTECCION -> {
                    if(p.getRonda()>=9 && amenazaArea(rivales)) {
                        var desprotegidos=vivos.stream().filter(x->!x.tieneEstado(EstadoTemporal.PROTECCION_50)).toList();
                        if(!desprotegidos.isEmpty()) {
                            double valor=desprotegidos.stream().mapToDouble(x->Math.min(peligro.get(x),x.getPvActuales()+20)*.31).sum();
                            mejor=mejor(mejor,new Jugada(null,o,null,valor-8));
                        }
                    }
                }
                case DANIO -> {
                    double area=0;
                    for(var e:rivales) {
                        int d=CalculoCombate.danioPergamino(h,e,ef.cantidad(),ef.incendiario(),ef.escarcha());
                        double valor=ataqueValor(h,e,d,n);
                        if(p.getRonda()==15 && cuenta(p,DRAGON)>0) valor-=90;
                        if(ef.objetivo()==ENEMIGO) mejor=mejor(mejor,new Jugada(null,o,e,valor-(p.getRonda()>=14?8:18)));
                        else area+=valor;
                    }
                    if(ef.objetivo()==ENEMIGOS) mejor=mejor(mejor,new Jugada(null,o,null,area-(p.getRonda()>=14?11:21)));
                }
                default -> {}
            }
        }
        if(p.getRonda()==15 && cuenta(p,DRAGON)>0 && !objeto(p,DRAGON).cumpleRequisitos(h) && mejor.valor()<35)
            return new Jugada("defender",null,null,35);
        return mejor;
    }

    static Result jugar(List<ClaseHeroe> equipo,Plan plan,long semilla) {
        loot=compras=acciones=bajas=consumibles=pergaminos=0; ultimaBaja="-"; traslado=false;
        Partida p=new Partida(new Random(semilla));
        p.seleccionarHeroes(equipo, Dificultad.PRUEBAS);
        p.prepararCampamento(Dificultad.EXPERTO,1);
        if (variante.equals("Sable")) {
            var gabriel = p.getEquipo().getFirst();
            p.equipar(gabriel.getId(), objeto(p, "sable_luz").id());
        }
        campamento(p,plan,0);
        p.avanzarRonda(1);
        String causa="-";
        for(int vigilancia=0;vigilancia<2000;vigilancia++) {
            var estado=p.getEstado();
            if(estado==EstadoPartida.VICTORIA || estado==EstadoPartida.DERROTA) break;
            if(estado==EstadoPartida.ENTRE_COMBATES) {
                campamento(p,plan,p.getRonda());
                p.avanzarRonda(p.getRonda());
                continue;
            }
            var combate=p.getCombate();
            var vivos=p.getEquipo().stream().filter(Heroe::estaVivo).toList();
            var actor=(Heroe)combate.getOrdenActuacion().getFirst();
            var turno=combate.getTurno();
            var eleccion=decidir(p,actor,plan);
            if(eleccion.objeto()!=null) consumir(p,actor,eleccion.objeto(),eleccion.objetivo());
            else p.actuar(new AccionCombate(turno,actor.getId(),eleccion.id(),eleccion.objetivo()==null?null:eleccion.objetivo().getId()));
            acciones++;
            if(p.getRonda()>15) traslado=true;
            for(var x:vivos) if(!x.estaVivo()) {
                bajas++;
                var golpes=combate.getHistorial().stream().filter(e->e.turno()>=turno && x.getId().equals(e.objetivo()) && e.danio()>0).toList();
                if(!golpes.isEmpty()) ultimaBaja=golpes.getLast().habilidad();
            }
            if(p.getEstado()==EstadoPartida.DERROTA) causa=ultimaBaja;
            if(p.getEstado()==EstadoPartida.VICTORIA && p.getRonda()==15) {causa="Azrath cayó sin abrir la ruta"; break;}
            if(vigilancia==1999) causa="límite de acciones";
        }
        var ids = p.getEquipo().stream().map(Heroe::getId).collect(java.util.stream.Collectors.toSet());
        var gabriel = p.getEquipo().stream().filter(h -> h.getClase() == FORASTERO).findFirst().orElse(null);
        var golpes = p.getHistorial().stream().filter(e -> ids.contains(e.actor()) && !ids.contains(e.objetivo())
                && !e.habilidad().equals("traslado_azrath")).toList();
        danioEquipo = golpes.stream().mapToInt(EventoCombate::danio).sum();
        var deGabriel = golpes.stream().filter(e -> gabriel != null && e.actor().equals(gabriel.getId())).toList();
        danioGabriel = deGabriel.stream().mapToInt(EventoCombate::danio).sum();
        tirosGabriel = (int) deGabriel.stream().filter(e -> e.danio() > 0 || e.esquivado()).count();
        esquivasGabriel = (int) deGabriel.stream().filter(EventoCombate::esquivado).count();
        String eq=p.getEquipo().stream().map(h->h.getClase()+":"+h.getEquipo().get(RanuraEquipo.ARMAS).codigo()
                +":"+h.getPvActuales()+"/"+maxPV(h)).reduce((a,b)->a+","+b).orElse("");
        return new Result(p.getRonda(),p.getEstado(),(int)p.getEquipo().stream().filter(Heroe::estaVivo).count(),p.getOro(),loot,
                compras,acciones,p.getEquipo().stream().mapToInt(Heroe::getPmActuales).sum(),
                p.getEquipo().stream().mapToInt(Heroe::getPvActuales).sum(),causa,eq,traslado,bajas,ultimaBaja,consumibles,pergaminos);
    }
    public static void main(String[] args) {
        System.out.println("companeros;variante;sustituto;semilla;ronda;resultado;traslado;supervivientes;acciones;danio_gabriel;danio_equipo;golpes_gabriel;esquivas_gabriel;causa;equipo;oro;botin;compras");
        var clases = List.of(GUERRERO, MAGO, ARQUERO, SANADOR, PICARO);
        for (int i = 0; i < clases.size(); i++) for (int j = i+1; j < clases.size(); j++) {
            var a=clases.get(i);
            var b=clases.get(j);
            var sustituto=a==GUERRERO || b==GUERRERO ? (a==ARQUERO || b==ARQUERO ? PICARO : ARQUERO) : GUERRERO;
            for (long semilla : List.of(8447L, 2503L, 4381L)) for (String modo : List.of("Rifle", "Sable", "Control")) {
                variante=modo;
                Result r=jugar(List.of(modo.equals("Control") ? sustituto : FORASTERO,a,b), BASE, semilla);
                System.out.printf(Locale.ROOT,"%s + %s;%s;%s;%d;%d;%s;%s;%d;%d;%d;%d;%d;%d;%s;%s;%d;%d;%d%n",
                        a,b,modo,sustituto,semilla,r.ronda(),r.estado(),r.traslado(),r.supervivientes(),r.acciones(),
                        danioGabriel,danioEquipo,tirosGabriel,esquivasGabriel,r.causa(),r.equipo(),r.oro(),r.loot(),r.compras());
            }
        }
    }
}
