'use strict';

const juego = document.querySelector('#juego');
const resumen = document.querySelector('#resumen');
const aviso = document.querySelector('#aviso');
const ruta = '/api/partidas';
const clave = 'gauntlet-partida';
const nombres = {
    GUERRERO: 'Guerrero', MAGO: 'Mago', ARQUERO: 'Arquera', SANADOR: 'Sanadora', PICARO: 'Pícaro', FORASTERO: 'Forastero',
    GOBLIN: 'Goblin', GOBLIN_ARQUERO: 'Goblin arquero', ESQUELETO: 'Esqueleto', CHAMAN: 'Chamán', OGRO: 'Ogro',
    CABALLERO_OSCURO: 'Caballero oscuro', DRAGON: 'Azrath',
    NIGROMANTE: 'Nigromante', GOLEM_RUNICO: 'Gólem rúnico', VERDUGO_ESPECTRAL: 'Verdugo espectral',
    DRACONIANO_CIMITARRA: 'Draconiano con cimitarra', DRACONIANO_BALLESTA: 'Draconiano con ballesta',
    GUIVERNO: 'Guiverno', DRAGON_ESCARCHA: 'Vorgath', DRAGON_OBSIDIANA: 'Vitrion',
    DIOS_DRAGON: 'Dios Dragón',
    ARMAS: 'Armas', ARMADURAS: 'Armaduras', POCIONES: 'Pociones', PERGAMINOS: 'Pergaminos',
    DEFENSA: 'Defensa', INTERCEPTANDO: 'Listo para interceptar', BENDICION: 'Bendición', EVASION: 'Esquiva',
    RALENTIZACION: 'Ralentización', ENVENENADO: 'Veneno', QUEMADO: 'Quemadura', DEFENSA_DEBILITADA: 'Defensa debilitada',
    ESCARCHA: 'Escarcha · +4 PC', CORAZA_AGRIETADA: 'Coraza agrietada', VINCULO_ROTO: 'Vínculo roto',
    PURIFICADO: 'Purificado',
    CARGA_NUBE_PONZONOSA: 'Prepara Nube ponzoñosa', CARGA_ALIENTO_GLACIAL: 'Prepara Aliento glacial',
    CARGA_DERRUMBE: 'Prepara Derrumbe', CARGA_RUPTURA_VINCULO: 'Prepara Ruptura del vínculo',
    CARGA_FURIA_ANIMAL: 'Prepara Furia animal', CARGA_INCENDIO_CENIZA: 'Prepara Incendio de ceniza',
    CARGA_ONDA_RUNICA: 'Prepara Onda rúnica', MARCA_ESPECTRAL: 'Marca espectral',
    GUARDIA_OSEA_ACTIVA: 'Guardia ósea', GUARDIA_OSCURA_ACTIVA: 'Guardia oscura',
    CONTRAATAQUE_LISTO: 'Contraataque preparado', PROTECCION_50: 'Protección del 50 %'
};
const iconos = { GUERRERO: '⚔', MAGO: '✦', ARQUERO: '➶', SANADOR: '✚', PICARO: '◆',
    GOBLIN: '♦', ESQUELETO: '☠', CHAMAN: '✷', OGRO: '⬟', CABALLERO_OSCURO: '♜', DRAGON: '♞',
    DRACONIANO_BALLESTA: '➶' };
const spritesCombate = {
    GUERRERO: 'heroes/guerrero.png', MAGO: 'heroes/mago.png', ARQUERO: 'heroes/arquero.png', SANADOR: 'heroes/sanador.png?v=dabria',
    PICARO: 'heroes/picaro.png', FORASTERO: 'heroes/forastero_rifle.png',
    GOBLIN: 'enemigos/goblin.png?v=sprite-goblin', GOBLIN_ARQUERO: 'enemigos/goblin_arquero.png', ESQUELETO: 'enemigos/esqueleto.png', CHAMAN: 'enemigos/chaman.png', OGRO: 'enemigos/ogro.png',
    CABALLERO_OSCURO: 'enemigos/caballero_oscuro.png?v=sprite-caballero-oscuro', DRAGON: 'enemigos/dragon_rojo.png',
    NIGROMANTE: 'enemigos/nigromante.png', GOLEM_RUNICO: 'enemigos/golem_runico.png',
    VERDUGO_ESPECTRAL: 'enemigos/verdugo_espectral.png',
    DRACONIANO_CIMITARRA: 'enemigos/draconiano_cimitarra.png', DRACONIANO_BALLESTA: 'enemigos/draconiano_ballesta.png',
    GUIVERNO: 'enemigos/guiverno.png', DRAGON_ESCARCHA: 'enemigos/dragon_escarcha.png',
    DRAGON_OBSIDIANA: 'enemigos/dragon_obsidiana.png', DIOS_DRAGON: 'enemigos/dios_dragon.png'
};
const spritesDerrotados = new Map();
const jefesConPausaDeDerrota = new Set([
    'OGRO', 'GOLEM_RUNICO', 'VERDUGO_ESPECTRAL', 'DRAGON', 'DRAGON_ESCARCHA', 'DRAGON_OBSIDIANA', 'DIOS_DRAGON'
]);

function spriteCombatiente(combatiente) {
    const arma = combatiente.equipo?.ARMAS;
    if (combatiente.tipo === 'FORASTERO' && arma?.familiaArma === 'SABLE') {
        return 'heroes/forastero_sable.png';
    }
    if (combatiente.tipo === 'GUERRERO' && arma?.familiaArma === 'ESPADA' && arma.dosManos) {
        return 'heroes/guerrero_espadon.png';
    }
    if (combatiente.tipo === 'GUERRERO' && !combatiente.equipo?.ESCUDO) {
        return 'heroes/guerrero_noescudo.png';
    }
    if (combatiente.tipo === 'ARQUERO' && arma?.familiaArma === 'BALLESTA') {
        return 'heroes/arquero_ballesta.png';
    }
    if (combatiente.tipo === 'PICARO' && !combatiente.equipo?.DAGA_SECUNDARIA) {
        return 'heroes/picaro_unadaga.png';
    }
    return spritesCombate[combatiente.tipo];
}

async function cargarSpriteDerrotado(original, precarga = false) {
    if (!original) return null;
    const anterior = spritesDerrotados.get(original);
    if (anterior) {
        const ruta = await anterior;
        if (ruta || precarga) return ruta;
        if (spritesDerrotados.get(original) !== anterior) return spritesDerrotados.get(original);
    }
    const imagen = new Image();
    imagen.src = `imagenes/${original.replace(/\.png(?=\?|$)/, '_vencido.png')}`;
    const carga = imagen.decode().then(() => imagen.src, () => null);
    spritesDerrotados.set(original, carga);
    return carga;
}
const biografias = {
    GUERRERO: {
        titulo: 'Therakon - Guerrero',
        parrafos: [
            'Antiguo capitán de los Caballeros de la Luna Quebrada, Therakon renegó del culto tras descubrir las verdaderas intenciones del Padre Fundador: precipitar el fin del mundo. Acusado de herejía, se vio obligado a acabar con la vida de su mejor amigo en defensa propia.',

            'Desde entonces vive como mercenario, ocultando bajo su armadura los tatuajes que delatan su pasado como miembro de la orden. Ofrece su espada a cualquiera que pueda pagar por sus servicios, pero se niega a servir a tirano alguno.',

            'Los rumores acerca de antiguos caballeros de la Luna Quebrada que han jurado lealtad a Azrath lo han conducido hasta las fronteras de Uralia. Therakon pretende averiguar qué relación existe entre el dragón y las profecías del Padre Fundador, temiendo que sus antiguos hermanos hayan encontrado una forma de consumar aquello que él trató de impedir.'
        ]
    },
    MAGO: {
        titulo: 'Vaelthar - Mago',
        parrafos: [
            'Misterioso erudito cuyo dominio de la magia supera al de los más prestigiosos estudiosos. Posee un conocimiento extraordinario de la desaparecida civilización Kryptoi, sus costumbres y sus artes arcanas.',

            'Lo que nadie sabe es que Vaelthar es un Kryptoi inmortal que sobrevivió a un antiguo Cataclismo que ya casi nadie recuerda. Ocultando su verdadera naturaleza, lleva siglos recorriendo el mundo bajo distintas identidades, custodiando secretos de una civilización que todos creen extinta.',

            'Su llegada a Uralia obedece a la búsqueda del antiguo pergamino con el que Azrath fue invocado hace más de un siglo. Afirma que pretende estudiar sus propiedades, aunque su conocimiento de los acontecimientos que precedieron a la caída del reino resulta inquietantemente preciso. Quizá su interés por aquella tragedia sea mucho más personal de lo que está dispuesto a admitir.'
        ]
    },
    ARQUERO: {
        titulo: 'Lyra - Arquera',
        parrafos: [
            'Descendiente de una familia que huyó de Uralia durante su caída, Lyra creció en una pequeña comunidad de cazadores. Desde temprana edad aprendió a orientarse en los bosques, rastrear animales y manejar el arco. Su extraordinaria puntería le valió un puesto entre los exploradores encargados de proteger las fronteras de su territorio.',

            'Tras años al servicio de su pueblo, decidió abandonar su hogar y recorrer el mundo, ganándose la vida como exploradora y mercenaria. Su conocimiento del terreno y su capacidad para anticiparse al peligro la convierten en una valiosa compañera de viaje.',

            'La reciente desaparición de uno de sus antiguos compañeros, cuyo rastro se pierde en las tierras de Uralia, la ha llevado hasta las fronteras del reino que sus antepasados se vieron obligados a abandonar. Aunque conoce las leyendas sobre Azrath, no está dispuesta a dar por muerto a su compañero sin antes descubrir qué le ocurrió.'
        ]
    },
    SANADOR: {
        titulo: 'Dabria - Sanadora',
        parrafos: [
            'Originaria de Kael-Seriv, Dabria es una eminente estudiosa de la magia, especializada en las artes de la restauración y la creación de barreras energéticas. Su profundo conocimiento de la antigua civilización Kryptoi la llevó a investigar los acontecimientos que desencadenaron el Cataclismo.',

            'Tras descubrir una verdad inquietante en unos documentos prohibidos, decidió abandonar la capital. Desde entonces recorre el mundo en busca de respuestas, empleando su dominio del Eco para proteger y sanar a quienes lo necesitan.',

            'Una misteriosa aflicción ha comenzado a extenderse entre los habitantes de las poblaciones próximas a Uralia. Dabria ha reconocido en sus síntomas ciertas anomalías descritas en los antiguos documentos Kryptoi. Convencida de que el origen de este mal guarda relación con sus investigaciones, ha decidido adentrarse en las ruinas del reino para encontrar una cura y esclarecer los secretos que la obligaron a abandonar Kael-Seriv.'
        ]
    },
    PICARO: {
        titulo: 'Lykos - Pícaro',
        parrafos: [
            'Huérfano desde temprana edad, Lykos creció entre los callejones de Vhaldris, una próspera ciudad comercial donde la opulencia de la nobleza contrasta con la miseria de los barrios bajos. Fue acogido por el gremio de ladrones, cuyos miembros le dieron el nombre por el que se le conoce. Ni él mismo conoce su verdadera identidad ni sus orígenes.',

            'Tras abandonar el gremio, comenzó a recorrer el mundo como mercenario. Aunque desconfía de las grandes promesas y los ideales heroicos, posee su propio código de honor y jamás traiciona a quienes considera sus compañeros.',

            'Las leyendas acerca de las riquezas de la antigua corona de Uralia despertaron su interés. Según los rumores, buena parte del tesoro real permanece intacto entre las ruinas del reino. Atraído por la posibilidad de amasar una fortuna que le permita vivir sin depender de nadie, Lykos ha emprendido el viaje hacia aquellas tierras. Enfrentarse a un dragón, desde luego, no formaba parte de sus planes.'
        ]
    },
    FORASTERO: {
        titulo: 'Gabriel - Forastero',
        parrafos: [
            'Gabriel pertenece a las fuerzas especiales de Sylen y es uno de los pocos agentes de Mirandaris que han atravesado el portal hacia Aetherion. Tras perder a los integrantes de su expedición, se ha visto obligado a sobrevivir en un mundo cuyas leyes apenas comprende.',

            'Incapaz de canalizar la magia de manera natural, recurre a la avanzada tecnología de su tierra natal para enfrentarse a los peligros de este mundo desconocido. Equipado con su uniforme de combate Sylen, el sable energético Stryx y el rifle Nova LX, su entrenamiento militar y su capacidad de adaptación le han permitido sobrevivir allí donde otros habrían perecido.',

            'Los informes de Mirandaris apenas mencionaban las ruinas de Uralia. Sin embargo, al conocer la existencia de Azrath, una criatura procedente de otro mundo, Gabriel decidió emprender un viaje hacia el reino devastado. Quizá el secreto de su invocación encierre la clave para regresar a casa.'
        ]
    }
};
const atributosBase = { fuerza: 'FUE', defensa: 'DEF', inteligencia: 'INT', resistencia: 'RES',
    velocidad: 'VEL', destreza: 'DES' };
const atributos = { ...atributosBase, critico: 'Crítico', esquiva: 'Esquiva', potenciaMagica: 'Potencia mágica' };
const ranurasEquipo = { ARMAS: 'Arma', DAGA_SECUNDARIA: 'Daga secundaria', ESCUDO: 'Escudo', CABEZA: 'Cabeza',
    ARMADURAS: 'Torso', GUANTES: 'Guantes', BOTAS: 'Botas' };
const familiasArma = { ESPADA: 'Espada', DAGA: 'Daga', GARROTE: 'Garrote', HACHA: 'Hacha',
    VARA: 'Vara', ARCO: 'Arco', BALLESTA: 'Ballesta', RIFLE: 'Rifle', SABLE: 'Sable' };
const clasesConEscudo = ['GUERRERO', 'PICARO'];
const categorias = ['ARMAS', 'ARMADURAS', 'POCIONES', 'PERGAMINOS'];
const paneles = { recompensas: 'Recompensas', estado: 'Grupo', inventario: 'Inventario', equipo: 'Equipamiento', tienda: 'Tienda', nivel: 'Nivel' };
const dificultades = { PRUEBAS: 'Pruebas', FACIL: 'Normal', DIFICIL: 'Difícil', EXPERTO: 'Experto' };
const observarNombresCombate = new ResizeObserver(entradas => {
    for (const { target: titulo, contentRect } of entradas) {
        titulo.style.removeProperty('font-size');
        const anchoTexto = titulo.firstElementChild.getBoundingClientRect().width;
        if (anchoTexto > contentRect.width && contentRect.width > 0) {
            const tamanoBase = Number.parseFloat(getComputedStyle(titulo).fontSize);
            titulo.style.fontSize = `${tamanoBase * contentRect.width / anchoTexto}px`;
        }
    }
});
const observarTextosAtaque = new ResizeObserver(entradas => {
    for (const { target: espacio, contentRect } of entradas) {
        const texto = espacio.firstElementChild;
        texto.style.removeProperty('font-size');
        const anchoTexto = texto.getBoundingClientRect().width;
        if (contentRect.width > 0 && anchoTexto > contentRect.width) {
            const tamanoBase = Number.parseFloat(getComputedStyle(texto).fontSize);
            texto.style.fontSize = `${tamanoBase * (contentRect.width - 0.5) / anchoTexto}px`;
        }
    }
});
let partida;
let perfiles = [];
let fichasBestiario;
let paginaMiscelanea = null;

const historiasEnemigos = {
    GOBLIN: 'Los goblins de las galerías marcan sus dagas curvas con una muesca por cada incursión. La hoja curvada les permite cortar los tendones de enemigos más altos y huir antes de que puedan responder.',
    GOBLIN_ARQUERO: 'Los vigías goblin aprenden a disparar guiándose por el eco de los pasos. Recubren sus flechas con savia de los hongos que crecen bajo la fortaleza.',
    ESQUELETO: 'Los guardianes del antiguo puesto de avanzada siguen haciendo ronda. Conservan el escudo y la espada que recibieron al prestar juramento.',
    CHAMAN: 'Los chamanes guardan brasas de sus primeras hogueras en nudos de tela. Enseñan que el fuego recuerda el nombre de todo aquel que lo alimenta.',
    OGRO: 'El antiguo guardián de las mazmorras sigue en su puesto a cambio de poder comer lo que quiera y devorar a quien le plazca. Suele comerse a los prisioneros, aunque de vez en cuando cae algún goblin despistado.',
    CABALLERO_OSCURO: 'Antiguos miembros de la Orden de la Luna Quebrada que, tras la aparición de Azrath, vieron en el dragón la encarnación de las profecías del Padre Fundador. Abandonaron la orden para ponerse a su servicio, convencidos de que su poder precipitaría el fin del mundo. Ahora custodian sus dominios y consideran hereje a cualquiera que se oponga a su causa.',
    NIGROMANTE: 'Expulsados de Kael-Seriv, estos estudiosos probaron a fijar un eco de la voluntad en los huesos. Algunos de sus primeros sujetos aún les sirven de escolta.',
    GOLEM_RUNICO: 'Los Kryptoi levantaron esta figura para sostener un arco durante el Cataclismo. El arco se vino abajo hace siglos, pero las runas aún le ordenan mantener su puesto.',
    VERDUGO_ESPECTRAL: 'En vida ejecutaba las sentencias de un tribunal sin testigos. Ahora recorre las celdas vacías y marca a cualquiera que responda cuando pasa lista.',
    DRAGON: 'Lo llaman el Devorador de Reyes. Azrath fue invocado por un poderoso hechicero bajo las órdenes de un rey que ansiaba someter a los demás reinos. Incapaz de controlar a la criatura, el hechicero condenó a toda la región al dominio del dragón. Desde entonces, Azrath custodia celosamente el pergamino de su invocación, el único vínculo que permanece entre ambos mundos.',
    DRACONIANO_CIMITARRA: 'Creados con magia antigua para ser los guardianes de los pasos de montaña. Llevan hojas curvadas que aprenden a usar desde jóvenes. En combate buscan las junturas de la armadura para abrir paso a los virotes de sus compañeros.',
    DRACONIANO_BALLESTA: 'Los ballesteros vigilan los pasos desde cornisas talladas en la roca. Sus virotes se diseñaron para atravesar escamas, y su puntería letal hace que sus enemigos se escondan al ver sus sombras.',
    GUIVERNO: 'Los guivernos son una estirpe inferior y deformada de los dragones verdaderos. Anidan en riscos escarpados. Sus presas rara vez caen por el golpe del aguijón. El veneno hace el resto mientras el guiverno vigila desde lo alto. Los cazadores de dragones fabrican dagas con la punta de su cola, que conserva el veneno incluso después de la muerte.',
    DRAGON_ESCARCHA: 'Vorgath es el último de los dragones de hielo. Cuando su padre, el Dios Dragón, inició la Era del Fuego, redujo a cenizas al resto de su estirpe con un solo aliento. Se dice que el frío que albergaba Vorgath era tan profundo que ni siquiera aquellas llamas pudieron consumirlo. Su resistencia le granjeó el respeto de su padre, que desde entonces le permite morar cerca de su trono, solo a él le confió su verdadero nombre.',
    DRAGON_OBSIDIANA: 'Vitrion es el hijo más poderoso del Dios Dragón. Durante milenios ha templado su cuerpo en el magma que rodea el trono de su padre. Su aliento es puro magma y su coraza puede resistir el peso de una montaña. Todo ese tiempo se ha preparado para un solo día: aquel en su padre que decida iniciar la Era del Hielo. Entonces será el último dragón de fuego y su padre le confiará su verdadero nombre.',
    DIOS_DRAGON: 'Antes de que se alzara el primer reino, antes de que los mortales aprendieran a despertar la magia, él ya reinaba. Padre de todos los dragones y soberano de una estirpe más antigua que la memoria del mundo, porta en una de sus cabezas el fuego que todo lo consume y, en la otra, el hielo que todo lo preserva. Cuando despliega sus cuatro alas, el firmamento se oscurece. Ninguna espada mortal ha logrado hendir sus escamas doradas, y hasta el más poderoso de los dragones inclina la cabeza ante su presencia.\n\nLas antiguas profecías anuncian que, cuando llegue la hora, su aliento helado sepultará a todos los dragones de fuego salvo a uno. A él, y solo a él, le confiará su verdadero nombre, un secreto que ni siquiera los más antiguos de su estirpe se atreven a pronunciar.Así dará comienzo una nueva era de hielo, como tantas otras que la precedieron, perpetuando el ciclo de fuego y escarcha al que ha sometido su reino desde hace eones.\n\nNingún mortal ha regresado jamás de sus dominios para relatar las maravillas y los horrores que allí contempló.\n\nY ahora, por vuestra osadía, sois vosotros quienes comparecéis ante su trono.\n\nNo estáis ante un rey al que destronar, ni ante una bestia a la que dar muerte. Estáis ante aquel que ha visto nacer y perecer eras enteras, cuya voluntad gobierna el eterno ciclo del fuego y el hielo.\n\nContemplad al Dios Dragón, padre de todos los dragones, soberano de las eras y señor del principio y del fin.'
};

const armasNaturales = {
    NIGROMANTE: 'Magia funeraria. La Vara de osario puede aparecer como botín.',
    GOLEM_RUNICO: 'Puños de piedra.',
    VERDUGO_ESPECTRAL: 'Hacha espectral.',
    DRAGON: 'Garras y aliento de fuego.',
    GUIVERNO: 'Garras, aguijón y veneno.',
    DRAGON_ESCARCHA: 'Garras y magia de hielo.',
    DRAGON_OBSIDIANA: 'Cola acorazada y aliento de magma.',
    DIOS_DRAGON: 'Garras, hielo, fuego y magia del vínculo.',
    DRACONIANO_CIMITARRA: 'Cimitarra dracónica.',
    DRACONIANO_BALLESTA: 'Ballesta dracónica.'
};
let seleccion = [];
let dificultadElegida = 'FACIL';
let rondaInicial = 1;
let eligiendoDificultad = false;
let panel = 'recompensas';
let categoria = 'ARMAS';
const categoriasInventario = { inventario: 'TODOS', equipo: 'TODOS' };
let pocionAbierta;
let todosLosHeroes = true;
let heroeElegido;
let accionElegida;
let objetosAbiertos = false;
let heroesQueSubieron = [];
let ocupado = false;
let tiempoAviso;
const codigoKonami = ['ArrowUp', 'ArrowUp', 'ArrowDown', 'ArrowDown', 'ArrowLeft', 'ArrowRight', 'ArrowLeft', 'ArrowRight', 'b', 'a'];
let teclasKonami = [];
let partidaKonami;

function escapar(valor) {
    return String(valor ?? '').replace(/[&<>"']/g, signo => ({
        '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
    })[signo]);
}

function nombre(tipo) {
    return nombres[tipo] ?? String(tipo ?? '').replaceAll('_', ' ').toLowerCase();
}

function informar(mensaje) {
    clearTimeout(tiempoAviso);
    aviso.textContent = mensaje;
    aviso.hidden = !mensaje;
    if (mensaje) tiempoAviso = setTimeout(() => { aviso.hidden = true; }, 6500);
}

async function api(url, datos) {
    const respuesta = await fetch(url, datos === undefined ? {} : {
        method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(datos)
    });
    const contenido = await respuesta.json();
    if (!respuesta.ok) {
        const mensaje = contenido.mensaje ?? 'No se pudo completar la petición';
        const error = new Error(mensaje.replace(/\bPM\b/g, 'PC'));
        error.estado = respuesta.status;
        throw error;
    }
    return contenido;
}

function actualizar(nueva) {
    if (nueva.id !== partida?.id) {
        todosLosHeroes = true;
        categoriasInventario.inventario = 'TODOS';
        categoriasInventario.equipo = 'TODOS';
    }
    if (nueva.id !== partida?.id || nueva.ronda !== partida?.ronda || nueva.estado !== partida?.estado) {
        heroesQueSubieron = [];
    }
    if (nueva.id === partida?.id && nueva.estado === 'ENTRE_COMBATES' && partida.estado === 'COMBATE') {
        const nivelesPrevios = new Map(partida.heroes.map(heroe => [heroe.id, heroe.nivel]));
        heroesQueSubieron = nueva.heroes.filter(heroe => heroe.nivel > nivelesPrevios.get(heroe.id));
    }
    if (nueva.id !== partida?.id || nueva.estado !== partida?.estado) {
        pocionAbierta = null;
        panel = nueva.estado === 'CAMPAMENTO_INICIAL' ? 'estado' : 'recompensas';
        if (nueva.estado === 'CAMPAMENTO_INICIAL' && nueva.dificultad === 'PRUEBAS' && nueva.ronda === 15
            && nueva.tienda.some(({objeto}) => objeto.codigo === 'pergamino_requiem_dragon')) {
            panel = 'tienda';
            categoria = 'PERGAMINOS';
        }
        accionElegida = null;
        objetosAbiertos = false;
    }
    partida = nueva;
    localStorage.setItem(clave, partida.id);
}

async function operar(operacion, datos = {}, control) {
    if (ocupado) return false;
    ocupado = true;
    juego.setAttribute('aria-busy', 'true');
    informar('');
    const confirmaObjetivo = control?.dataset.accion === 'ejecutar-accion';
    try {
        if (confirmaObjetivo) {
            control.classList.add('accion-confirmada');
            await new Promise(resolve => setTimeout(resolve, 140));
            actualizarMenuAcciones(control.dataset.objeto ? 'objetos-combate' : 'elegir-accion',
                control.dataset.objeto ? '' : control.dataset.habilidad);
        }
        const nueva = operacion === 'crear' || operacion === 'devorador-de-reyes'
            ? await api(operacion === 'crear' ? ruta : `${ruta}/devorador-de-reyes`, {})
            : await api(`${ruta}/${partida.id}/${operacion}`, { version: partida.version, ...datos });
        const mismaPartida = nueva.id === partida?.id;
        let eventos = mismaPartida ? nueva.historial.slice(partida.historial.length)
            : nueva.devoradorDeReyes ? nueva.historial : [];
        if (eventos.length && (!mismaPartida || partida.ronda !== nueva.ronda || partida.estado === 'CAMPAMENTO_INICIAL')) {
            const anteriores = eventos.filter(evento => evento.turno < nueva.primerTurnoCombate);
            if (anteriores.length) await reproducirAcciones(anteriores, nueva);
            eventos = eventos.filter(evento => evento.turno >= nueva.primerTurnoCombate);
            actualizar(nueva);
            mostrar();
        }
        if (eventos.length) await reproducirAcciones(eventos, nueva);
        if (partida !== nueva) actualizar(nueva);
        if (control && !confirmaObjetivo) await confirmarAccionCampamento(control);
        return true;
    } catch (error) {
        informar(error.message);
        if (error.estado === 409 && partida) {
            try {
                actualizar(await api(`${ruta}/${partida.id}`));
            } catch (errorConsulta) {
                if (errorConsulta.estado === 404) volverAlInicio();
            }
        } else if (error.estado === 404) {
            volverAlInicio();
        }
        return false;
    } finally {
        ocupado = false;
        juego.setAttribute('aria-busy', 'false');
        mostrar();
    }
}

async function confirmarAccionCampamento(control) {
    const mensajes = {
        pocion: 'Poción usada'
    };
    const accion = control.dataset.accion;
    const texto = mensajes[accion];
    control.classList.add('accion-confirmada');
    if (texto) {
        const aviso = document.createElement('span');
        aviso.className = 'confirmacion-campamento';
        aviso.setAttribute('role', 'status');
        control.append(aviso);
        aviso.textContent = texto;
    }
    await new Promise(resolve => setTimeout(resolve, 500));
}

async function operarTransaccion(control, operacion, datos) {
    const oroAnterior = partida.oro;
    const { accion, valor } = control.dataset;
    const posicion = control.getBoundingClientRect();
    if (operacion === 'comprar') control.classList.add('accion-confirmada');
    if (!await operar(operacion, datos)) return;

    const saldo = partida.oro - oroAnterior;
    const signo = saldo < 0 ? '−' : saldo > 0 ? '+' : '';
    const aviso = document.createElement('span');
    aviso.className = 'confirmacion-campamento';
    aviso.setAttribute('role', 'status');
    aviso.textContent = `${signo}${Math.abs(saldo)} MO`;
    const botonActual = juego.querySelector(`button[data-accion="${accion}"][data-valor="${CSS.escape(valor)}"]`);
    if (botonActual) {
        botonActual.classList.add('accion-confirmada');
        botonActual.append(aviso);
        setTimeout(() => botonActual.classList.remove('accion-confirmada'), 150);
    } else {
        aviso.classList.add('confirmacion-sin-boton');
        aviso.style.left = `${posicion.left}px`;
        aviso.style.top = `${posicion.top}px`;
        document.body.append(aviso);
    }
    setTimeout(() => aviso.remove(), 500);
}

function agruparAcciones(eventos) {
    const acciones = [];
    for (const evento of eventos) {
        const anterior = acciones.at(-1);
        if (anterior && anterior[0].turno === evento.turno && anterior[0].actor === evento.actor
            && anterior[0].habilidad === evento.habilidad) {
            anterior.push(evento);
        } else {
            acciones.push([evento]);
        }
    }
    return acciones;
}

function textoAccion(accion, anterior, mostrarResultado = true) {
    if (!accion) return '';
    const intercepto = anterior?.[0].habilidad === 'golpe_interceptado'
        && anterior[0].turno === accion[0].turno;
    return (intercepto ? anterior.concat(accion) : accion).map(evento => textoEvento(evento, mostrarResultado)).join(' ');
}

function marcarTurnoEnEscenario(figura) {
    const tarjeta = figura?.closest('.luchador')?.querySelector('.tarjeta');
    const anterior = juego.querySelector('.escenario .tarjeta.activo');
    if (anterior !== tarjeta) {
        anterior?.classList.remove('activo');
        tarjeta?.classList.add('activo');
    }
    const retrato = figura?.querySelector('.retrato-combate');
    const destino = retrato?.querySelector('.estados-combate') ?? retrato;
    const indicador = juego.querySelector('.escenario .indicador-turno');
    if (!destino) {
        indicador?.remove();
    } else if (indicador?.parentElement !== destino) {
        destino.append(indicador ?? crearIndicadorTurno());
    }
}

function crearIndicadorTurno() {
    const indicador = document.createElement('span');
    indicador.className = 'indicador-turno';
    indicador.setAttribute('aria-hidden', 'true');
    return indicador;
}

async function reproducirAcciones(eventos, nueva) {
    const aviso = juego.querySelector('.ultima-accion');
    if (!aviso) return;
    const turnoActual = juego.querySelector('.turno-actual');
    const siguientes = juego.querySelector('.turnos-siguientes');
    const heroes = new Set(nueva.heroes.map(heroe => heroe.id));
    const introduccion = dialogoDeApertura(nueva);
    const turnos = new Map();
    for (const evento of eventos) {
        if (!turnos.has(evento.turno) && evento.habilidad !== 'golpe_interceptado' && !esDialogo(evento)) {
            turnos.set(evento.turno, { id: evento.actor, nombre: nombre(evento.tipoActor), esHeroe: heroes.has(evento.actor) });
        }
    }
    const actores = [...turnos.values()];
    const previstos = nueva.estado === 'COMBATE' ? siguientesTurnos(nueva, true) : [];
    const figuras = new Map([...juego.querySelectorAll('[data-combatiente]')].map(luchador =>
        [luchador.dataset.combatiente, luchador.querySelector('.figura-combate')]));
    const muertesConDialogo = new Set(eventos.filter(evento => evento.habilidad === 'dialogo_muerte').map(evento => evento.actor));
    const mostrarPosesTrasImpacto = async afectados => {
        const visibles = afectados.filter(combatiente => figuras.has(combatiente.id));
        await Promise.all(visibles.map(combatiente => mostrarSpriteCombatiente(combatiente, figuras.get(combatiente.id))));
        if (visibles.some(combatiente => combatiente.pv === 0 && jefesConPausaDeDerrota.has(combatiente.tipo))) {
            await new Promise(resolve => setTimeout(resolve, 2000));
        }
    };
    const combatientes = new Map(partida.heroes.concat(partida.enemigos)
        .map(combatiente => [combatiente.id, { ...combatiente }]));
    const lleganRefuerzos = eventos.some(evento => evento.habilidad === 'llegan_draconianos');
    const refuerzos = lleganRefuerzos
        ? nueva.enemigos.filter(enemigo => !combatientes.has(enemigo.id)
            || enemigo.tipo === 'DRACONIANO_CIMITARRA' || enemigo.tipo === 'DRACONIANO_BALLESTA')
        : [];
    for (const enemigo of refuerzos) {
        figuras.get(enemigo.id)?.closest('.luchador').remove();
        figuras.delete(enemigo.id);
        combatientes.set(enemigo.id, { ...enemigo });
    }
    const aplicarPc = (id, diferencia) => {
        const combatiente = combatientes.get(id);
        if (!combatiente || !diferencia) return;
        combatiente.pm += diferencia;
        actualizarBarraRecurso(combatiente, figuras.get(id), 'PC');
    };
    const aplicarEstados = (id, estados) => {
        const combatiente = combatientes.get(id);
        if (!combatiente || !estados) return;
        combatiente.estados = estados;
        mostrarEstados(figuras.get(id), combatiente.pv > 0 ? estados : {});
    };
    const aplicarAjuste = (ajuste, sentido) => {
        aplicarPc(ajuste.combatiente, ajuste.cambioPc * sentido);
        aplicarEstados(ajuste.combatiente, sentido > 0 ? ajuste.estados?.despues : ajuste.estados?.antes);
    };
    const aplicarEfectos = (evento, sentido, afectados) => {
        for (const [id, diferencia] of [[evento.objetivo, evento.curacion - evento.danio],
            [evento.actor, evento.curacionActor ?? 0]]) {
            const combatiente = combatientes.get(id);
            if (!combatiente || !diferencia) continue;
            const estabaVivo = combatiente.pv > 0;
            combatiente.pv += diferencia * sentido;
            actualizarBarraRecurso(combatiente, figuras.get(id), 'PV');
            if (estabaVivo !== (combatiente.pv > 0)) {
                afectados.add(combatiente);
                mostrarEstados(figuras.get(id), combatiente.pv > 0 ? combatiente.estados : {});
            }
        }
        aplicarPc(evento.objetivo, (evento.magiaRecuperada ?? 0) * sentido);
        aplicarEstados(evento.objetivo, sentido > 0 ? evento.cambioEstados?.despues : evento.cambioEstados?.antes);
    };
    // Al abrir un combate, la primera vista ya incluye los turnos iniciales de los enemigos.
    if (partida === nueva || refuerzos.length) {
        const cambios = new Set();
        const rebobinar = id => partida === nueva || refuerzos.some(enemigo => enemigo.id === id);
        for (const evento of eventos.slice().reverse()) {
            for (const ajuste of (evento.ajustesPosteriores ?? []).slice().reverse()) {
                if (rebobinar(ajuste.combatiente)) aplicarAjuste(ajuste, -1);
            }
            aplicarEfectos({
                ...evento,
                objetivo: rebobinar(evento.objetivo) ? evento.objetivo : null,
                actor: rebobinar(evento.actor) ? evento.actor : null
            }, -1, cambios);
            for (const ajuste of (evento.ajustesPrevios ?? []).slice().reverse()) {
                if (rebobinar(ajuste.combatiente)) aplicarAjuste(ajuste, -1);
            }
        }
        await Promise.all([...cambios].map(combatiente => mostrarSpriteCombatiente(combatiente, figuras.get(combatiente.id))));
    }
    let anterior;
    let actorDelTurno;
    const despedidasMostradas = new Set();
    for (const accion of agruparAcciones(eventos)) {
        const eventoPrincipal = accion[0];
        if (esDialogo(eventoPrincipal)) {
            const esDespedida = eventoPrincipal.habilidad === 'dialogo_muerte';
            const repetirDespedida = esDespedida && despedidasMostradas.has(eventoPrincipal.actor);
            const esApertura = eventoPrincipal === introduccion?.dialogo;
            const mostrarCincoSegundos = !esApertura || introduccion.enemigoPrimero;
            if (esApertura) marcarTurnoEnEscenario();
            const aperturaVisible = aviso.classList.contains('dialogo-combate') && !esApertura;
            if (!repetirDespedida) {
                aviso.classList.add('dialogo-combate');
                aviso.textContent = textoEvento(eventoPrincipal);
                aviso.scrollTop = 0;
                if (mostrarCincoSegundos) await new Promise(resolve => setTimeout(resolve, 5000));
                if (!esApertura) {
                    aviso.textContent = aperturaVisible && introduccion ? textoEvento(introduccion.dialogo) : '';
                    aviso.classList.toggle('dialogo-combate', aperturaVisible);
                }
            }
            for (const ajuste of eventoPrincipal.ajustesPosteriores ?? []) aplicarAjuste(ajuste, 1);
            if (esDespedida && !repetirDespedida) {
                despedidasMostradas.add(eventoPrincipal.actor);
                const derrotado = combatientes.get(eventoPrincipal.actor);
                if (derrotado) await mostrarPosesTrasImpacto([derrotado]);
            }
            continue;
        }
        if (accion.includes(introduccion?.cierre)) aviso.classList.remove('dialogo-combate');
        const mostrarResultado = !aviso.classList.contains('dialogo-combate');
        const lleganGuardias = accion[0].habilidad === 'llegan_draconianos';
        if (anterior?.[0].turno !== accion[0].turno) {
            const actor = actores.shift();
            if (actor) {
                actorDelTurno = actor.id;
                turnoActual.querySelector('strong').textContent = actor.nombre;
                turnoActual.dataset.bando = actor.esHeroe ? 'heroe' : 'enemigo';
                marcarTurnoEnEscenario(figuras.get(actor.id));
                siguientes.innerHTML = textoSiguientesTurnos(actores.concat(previstos).slice(0, 4));
            }
        }
        const textoResultado = textoAccion(accion, anterior);
        if (mostrarResultado) aviso.textContent = textoAccion(accion, anterior, false);
        aviso.scrollTop = 0;
        anterior = accion;
        if (lleganGuardias) {
            const bando = juego.querySelector('.escenario > .bando-enemigos');
            for (const { id } of refuerzos) {
                const enemigo = combatientes.get(id);
                bando.insertAdjacentHTML('beforeend', luchador(enemigo));
                const figura = bando.lastElementChild.querySelector('.figura-combate');
                figuras.set(enemigo.id, figura);
                await mostrarSpriteCombatiente(enemigo, figura);
            }
            for (const evento of accion) {
                for (const ajuste of evento.ajustesPosteriores ?? []) aplicarAjuste(ajuste, 1);
            }
            await new Promise(resolve => setTimeout(resolve, 650));
            continue;
        }
        for (const ajuste of accion[0].ajustesPrevios ?? []) aplicarAjuste(ajuste, 1);
        if (!['veneno', 'quemadura'].includes(accion[0].habilidad)) {
            await animarFiguras([figuras.get(accion[0].actor)], 'accion-en-curso');
        }
        if (mostrarResultado) aviso.textContent = textoResultado;

        const resultados = new Map();
        const sumarResultado = (id, danio, curacion, esquivado = false, pc = 0) => {
            const figura = figuras.get(id);
            if (!figura || !(danio || curacion || esquivado || pc)) return;
            const resultado = resultados.get(figura) ?? { danio: 0, curacion: 0, esquivado: false, pc: 0 };
            resultado.danio += danio;
            resultado.curacion += curacion;
            resultado.esquivado ||= esquivado;
            resultado.pc += pc;
            resultados.set(figura, resultado);
        };
        for (const evento of accion) {
            sumarResultado(evento.objetivo, evento.danio, evento.curacion, evento.esquivado, evento.magiaRecuperada);
            sumarResultado(evento.actor, 0, evento.curacionActor ?? 0);
        }
        const indicadores = [];
        const cambios = new Set();
        for (const evento of accion) {
            if (evento !== accion[0]) {
                for (const ajuste of evento.ajustesPrevios ?? []) aplicarAjuste(ajuste, 1);
            }
            aplicarEfectos(evento, 1, cambios);
        }
        const golpeados = [];
        const curados = [];
        const esquivaron = [];
        for (const [figura, resultado] of resultados) {
            const indicador = document.createElement('div');
            indicador.className = 'resultado-combate';
            indicador.setAttribute('aria-hidden', 'true');
            if (resultado.danio) {
                indicador.append(etiquetaResultado(`−${resultado.danio} PV`, 'danio'));
                golpeados.push(figura);
            }
            if (resultado.curacion) {
                indicador.append(etiquetaResultado(`+${resultado.curacion} PV`, 'curacion'));
                if (!resultado.danio) curados.push(figura);
            }
            if (resultado.pc) {
                indicador.append(etiquetaResultado(`+${resultado.pc} PC`, 'curacion'));
                if (!resultado.danio && !resultado.curacion) curados.push(figura);
            }
            if (resultado.esquivado) {
                indicador.append(etiquetaResultado('Esquiva', 'esquiva'));
                if (!resultado.danio && !resultado.curacion) esquivaron.push(figura);
            }
            const retrato = figura.querySelector('.retrato-combate');
            const estados = retrato.querySelector('.estados-combate');
            (estados ?? retrato).append(indicador);
            indicadores.push(indicador);
        }
        await Promise.all([
            animarFiguras(golpeados, 'golpe-recibido'),
            animarFiguras(curados, 'curacion-recibida'),
            animarFiguras(esquivaron, 'esquiva-realizada')
        ]);
        indicadores.forEach(indicador => indicador.remove());
        for (const evento of accion) {
            for (const ajuste of evento.ajustesPosteriores ?? []) aplicarAjuste(ajuste, 1);
        }
        await mostrarPosesTrasImpacto([...cambios].filter(combatiente => combatiente.pv > 0 || !muertesConDialogo.has(combatiente.id)));
        if (combatientes.get(actorDelTurno)?.pv === 0) marcarTurnoEnEscenario();
        if (!resultados.size && accion[0].habilidad !== 'golpe_interceptado') {
            await new Promise(resolve => setTimeout(resolve, 250));
        }
    }
    if (partida.estado === 'COMBATE' && ['ENTRE_COMBATES', 'VICTORIA', 'DERROTA'].includes(nueva.estado)) {
        await new Promise(resolve => setTimeout(resolve, 950));
    }
}

function actualizarBarraRecurso(combatiente, figura, recurso) {
    const barra = figura?.closest('.luchador').querySelector(`.barra[data-recurso="${recurso}"]`);
    if (!barra) return;
    const clave = recurso === 'PV' ? 'pv' : 'pm';
    const maximo = combatiente.base[`${clave}Maximos`];
    barra.querySelector('span').textContent = `${combatiente[clave]}/${maximo} ${recurso}`;
    barra.querySelector('progress').value = combatiente[clave];
}

async function mostrarSpriteCombatiente(combatiente, figura) {
    const imagen = figura?.querySelector('.sprite-combate');
    if (!imagen) return;
    figura.closest('.luchador').classList.toggle('caido', combatiente.pv === 0);
    const sprite = spriteCombatiente(combatiente);
    const derrotado = combatiente.pv === 0 ? await cargarSpriteDerrotado(sprite) : null;
    imagen.src = derrotado ?? `imagenes/${sprite}`;
    imagen.classList.toggle('sprite-vencido', Boolean(derrotado));
}

function etiquetaResultado(texto, clase) {
    const etiqueta = document.createElement('span');
    etiqueta.className = clase;
    etiqueta.textContent = texto;
    return etiqueta;
}

async function animarFiguras(figuras, clase) {
    const animaciones = [];
    for (const figura of figuras) {
        if (!figura) continue;
        figura.classList.add(clase);
        animaciones.push(...figura.getAnimations().map(animacion => animacion.finished));
    }
    await Promise.allSettled(animaciones);
    for (const figura of figuras) figura?.classList.remove(clase);
}

function volverAlInicio() {
    partida = null;
    seleccion = [];
    eligiendoDificultad = false;
    localStorage.removeItem(clave);
    mostrar();
}

function boton(texto, accion, valor = '', opciones = '', icono = '') {
    const contenido = icono ? `<span class="accion-con-icono">${icono}<span class="espacio-texto-ataque"><span>${escapar(texto)}</span></span></span>` : escapar(texto);
    return `<button type="button" data-accion="${accion}" data-valor="${escapar(valor)}" ${opciones}>${contenido}</button>`;
}

function mostrar() {
    observarNombresCombate.disconnect();
    observarTextosAtaque.disconnect();
    resumen.innerHTML = partida ? `
        ${partida.devoradorDeReyes ? `<span>Devorador de Reyes</span><span>Asedio ${partida.ronda}</span>`
            : partida.ronda ? `<span>${dificultades[partida.dificultad] ?? dificultades.FACIL}</span><span>Ronda ${partida.ronda} de ${partida.totalRondas}</span><span>${partida.oroIlimitado ? '∞' : partida.oro} MO</span>` : ''}
        ${boton('Reiniciar', 'reiniciar')}
        ${partida.devoradorDeReyes || partida.estado === 'SELECCION_PERSONAJES' ? boton('Portada', 'portada') : ''}` : '';
    if (paginaMiscelanea === 'conceptos') {
        mostrarConceptos();
    } else if (paginaMiscelanea === 'bestiario') {
        mostrarBestiario();
    } else if (!partida) {
        juego.innerHTML = `<section class="inicio">
            <h1 class="titulo-portada">AETHERION</h1>
            <p class="subtitulo-portada">Las cenizas de Uralia</p>
            <p><em>Donde un reino cayó, cinco héroes desafiarán al destino.</em></p>
            <div class="fila">
                ${boton('Nueva partida', 'elegir-dificultad', '', `class="principal" aria-expanded="${eligiendoDificultad}"`)}
                ${boton('Devorador de Reyes', 'devorador-de-reyes')}
            </div>
            ${eligiendoDificultad ? `<div class="fila">
                <label>Dificultad <select id="dificultad">${Object.entries(dificultades).map(([codigo, etiqueta]) =>
                    `<option value="${codigo}" ${codigo === dificultadElegida ? 'selected' : ''}>${etiqueta}</option>`).join('')}</select></label>
                ${boton('Elegir héroes', 'crear')}
            </div>` : ''}
            <details class="detalle-seleccion historia-portada">
                <summary><span>Leer la historia</span><span>Ocultar la historia</span></summary>
                <p>Hace más de un siglo, el rey de Uralia, cegado por su ambición, consagró incontables riquezas y esfuerzos a la búsqueda de un antiguo pergamino. Según rezaba la leyenda, sus arcanas inscripciones permitían invocar a una criatura de poder inconmensurable. Quien lograra someterla a su voluntad tendría el mundo entero a sus pies.</p>
                <p>Tras hacerse con el codiciado pergamino, el monarca recurrió a un poderoso hechicero para llevar a cabo la invocación. Ninguno de los dos alcanzaba a comprender la magnitud de aquello que estaban a punto de desencadenar.</p>
                <p>Así llegó a Aetherion Azrath, un colosal dragón de fuego procedente de un mundo remoto en el que los dragones eran los únicos soberanos.</p>
                <p>Ni las artes del hechicero fueron suficientes para doblegar a la criatura ni los ejércitos de Uralia pudieron contener su furia. Las fortalezas sucumbieron, las ciudades ardieron y cuantos no lograron escapar fueron devorados o reducidos a cenizas. El sueño de conquista de un monarca acabó por convertirse en la condena de todo su pueblo.</p>
                <p>Desde entonces, Azrath, conocido como el Devorador de Reyes, reina sobre los vestigios de aquella tierra. Más de cien años han transcurrido desde su llegada, y de lo que antaño fue un próspero reino apenas perduran ruinas, leyendas y cenizas.</p>
                <p>Hasta que un día, por designio del destino o por el capricho de la casualidad, cinco desconocidos cruzaron sus caminos en las fronteras de Uralia. Cada uno había llegado hasta allí movido por sus propias razones, cargando con el peso de su pasado y, en algunos casos, con secretos que jamás debían salir a la luz.</p>
                <p>Ninguno de ellos podía imaginar que aquel encuentro marcaría el comienzo de una gesta cuyo alcance trascendería las fronteras de su propio mundo.</p>
                <p><strong>Pues entre las cenizas de Uralia aguarda algo mucho más antiguo y terrible que la ambición de un rey.</strong></p>
            </details>
        </section>`;
    } else if (partida.estado === 'SELECCION_PERSONAJES') {
        mostrarSeleccion();
    } else if (partida.estado === 'COMBATE') {
        mostrarCombate();
    } else if (partida.devoradorDeReyes) {
        mostrarFinAsedio();
    } else if (partida.estado === 'ENTRE_COMBATES' || partida.estado === 'CAMPAMENTO_INICIAL') {
        mostrarCampamento();
    } else {
        const victoria = partida.estado === 'VICTORIA';
        juego.innerHTML = `<section class="inicio">
            <div class="insignia" aria-hidden="true">${victoria ? '♜' : '⚔'}</div>
            <h1>${victoria ? 'Victoria' : 'Derrota'}</h1>
            <p>${victoria ? (partida.ronda > 15
                ? 'El Dios Dragón ha caído. Los héroes regresan a su mundo por última vez antes de que se cierre el vínculo.'
                : `Azrath ha caído. La región queda libre de su dominio. Has superado las ${partida.totalRondas} rondas.`)
                : `Tu equipo cayó en la ronda ${partida.ronda}.`}</p>
            ${boton('Volver a jugar', 'reiniciar', '', 'class="principal"')}
        </section>${historial()}`;
    }
}

function mostrarFinAsedio() {
    const azrathVive = partida.estado === 'ENTRE_COMBATES';
    const superados = partida.ronda - (azrathVive ? 0 : 1);
    const recompensa = partida.recompensa;
    juego.innerHTML = `<section class="inicio">
        <h1>${azrathVive ? 'Azrath resiste' : 'Azrath ha caído'}</h1>
        <p>Asedios superados: <strong>${superados}</strong></p>
        ${azrathVive ? `<p>El grupo gana ${recompensa.experiencia} EXP por héroe y ${recompensa.oro} MO. Volverá con los mismos héroes, recuperados y con las mejoras que pueda pagar.</p>
        <p>${partida.heroes.map(heroe => `${escapar(nombre(heroe.tipo))} · nivel ${heroe.nivel}`).join(' / ')}</p>
        ${boton('Siguiente asedio', 'avanzar', '', 'class="principal"')}`
        : boton('Volver a jugar', 'reiniciar', '', 'class="principal"')}
    </section>${historial()}`;
}

function nombresDelEncuentro(tipos) {
    const cantidades = new Map();
    for (const tipo of tipos) cantidades.set(tipo, (cantidades.get(tipo) ?? 0) + 1);
    return [...cantidades].map(([tipo, cantidad]) => cantidad > 1 ? `${cantidad} × ${nombre(tipo)}` : nombre(tipo)).join(', ');
}

function mostrarSeleccion() {
    const detallesAbiertos = new Set([...juego.querySelectorAll('.detalle-seleccion[open]')].map(detalle => detalle.dataset.detalle));
    const combates = partida.combatesDePruebas ?? Array.from({length: 20}, (_, i) =>
        ({ ronda: i + 1, enemigos: [], refuerzos: [] }));
    juego.innerHTML = `<h1>Elige a tus héroes</h1>
        <div class="fila">
            ${boton('Iniciar la aventura', 'iniciar', '', `class="principal" ${seleccion.length === 3 ? '' : 'disabled'}`)}
            ${dificultadElegida === 'PRUEBAS' ? `<label class="selector-combate-pruebas">Combate inicial <select id="ronda-inicial">${combates
                .map(({ ronda, enemigos, refuerzos }) => {
                    const rivales = nombresDelEncuentro(enemigos);
                    const llegada = refuerzos.length ? ` + ${nombresDelEncuentro(refuerzos)}` : '';
                    return `<option value="${ronda}" ${ronda === rondaInicial ? 'selected' : ''}>Combate ${ronda}${rivales ? ` · ${escapar(rivales + llegada)}` : ''}</option>`;
                }).join('')}</select></label>` : ''}
        </div>
        <p class="ayuda">${seleccion.length} de 3 clases seleccionadas</p>
        <div class="rejilla seleccion-heroes">${perfiles.filter(perfil => !perfil.secreta || dificultadElegida === 'PRUEBAS' || partida.gabrielDesbloqueado)
            .map(({clase, base, equipoInicial, regaloInicial}) => {
            const { titulo, parrafos } = biografias[clase];
            const equipoAgrupado = new Map();
            for (const objeto of equipoInicial ?? []) {
                const entrada = equipoAgrupado.get(objeto.codigo);
                equipoAgrupado.set(objeto.codigo, {objeto, cantidad: (entrada?.cantidad ?? 0) + 1});
            }
            const detalleEquipo = `equipo-${clase}`;
            return `<article class="tarjeta ficha-seleccion" data-tipo="${clase}">
                <div class="retrato-seleccion"><img src="imagenes/${spritesCombate[clase]}" alt=""></div>
                <h2>${escapar(titulo)}</h2>
                <small>${base.pvMaximos} PV · ${base.pmMaximos} PC · Esquiva ${base.esquiva} · Crítico ${base.destreza ?? base.critico}</small>
                <small>${Object.entries(atributosBase).filter(([clave]) => clave in base)
                    .map(([clave, etiqueta]) => `${etiqueta} ${base[clave]}`).join(' · ')}</small>
                ${equipoAgrupado.size || regaloInicial ? `<details class="detalle-seleccion" data-detalle="${detalleEquipo}"${detallesAbiertos.has(detalleEquipo) ? ' open' : ''}>
                    <summary><span>Ver equipo inicial</span><span>Ocultar equipo inicial</span></summary>
                    <ul class="equipo-seleccion" role="list">${[...equipoAgrupado.values()].map(({objeto, cantidad}) => `<li class="cabecera-objeto">
                        ${iconoObjeto(objeto)}<small>${escapar(nombreObjeto(objeto))}${cantidad > 1 ? ` x ${cantidad}` : ''}</small>
                    </li>`).join('')}
                        ${regaloInicial ? `<li class="cabecera-objeto">
                            ${iconoObjeto(regaloInicial)}
                            <small>${regaloInicial.ranura ? 'Arma de reserva' : 'Aporta'} · ${regaloInicial.categoria === 'PERGAMINOS' ? 'Pergamino de ' : ''}${escapar(nombreObjeto(regaloInicial))}</small>
                        </li>` : ''}
                    </ul>
                </details>` : ''}
                <details class="detalle-seleccion" data-detalle="${clase}"${detallesAbiertos.has(clase) ? ' open' : ''}>
                    <summary><span>Ver historia</span><span>Ocultar historia</span></summary>
                    ${parrafos.map(parrafo => `<p>${escapar(parrafo)}</p>`).join('')}
                </details>
                ${boton('Elegir', 'clase', clase, `aria-label="Elegir a ${escapar(titulo)}" aria-pressed="${seleccion.includes(clase)}"`)}
            </article>`;
        }).join('')}
            <article class="tarjeta ficha-seleccion">
                <h2>Miscelánea</h2>
                <div class="fila">
                    ${boton('Conceptos básicos', 'conceptos')}
                    ${boton('Bestiario', 'bestiario')}
                </div>
            </article>
        </div>`;
}

function listaHabilidadesEnemigo(habilidades) {
    return `<ul>${habilidades.map(habilidad => `<li><strong>${escapar(habilidad.nombre)}</strong>
        · ${habilidad.costePm} PC <small>${escapar(habilidad.descripcion)}</small></li>`).join('')}</ul>`;
}

function mostrarConceptos() {
    juego.innerHTML = `<div class="fila">${boton('Volver a la selección', 'cerrar-miscelanea')}</div>`;
    juego.append(document.querySelector('#guia-conceptos').content.cloneNode(true));
    const espada = {codigo: 'espada_antigua', familiaArma: 'ESPADA', calidad: 'NORMAL'};
    juego.querySelector('.ejemplo-iconos').innerHTML = `
        <span>${iconoAtaque(espada, true)} Espadazo · 0 PC</span>
        <span>${iconoAtaque(espada, false)} Corte de ultratumba · 4 PC</span>`;
}

function mostrarBestiario() {
    juego.innerHTML = `<div class="fila">${boton('Volver a la selección', 'cerrar-miscelanea')}</div>
        <h1>Bestiario</h1>
        <p>PV por dificultad · Normal / Difícil / Experto. El guion indica que el enemigo no aparece en esa dificultad.</p>
        <div class="rejilla seleccion-heroes bestiario">${fichasBestiario.map(({ tipo, base, pvPorDificultad, habilidades, botin, pasivas }) => {
            const vida = pvPorDificultad
                ? ['FACIL', 'DIFICIL', 'EXPERTO'].map(modo => pvPorDificultad[modo] ?? '-').join('/') + ' PV'
                : `${base.pvMaximos} PV base`;
            const armas = botin.armas.map(arma => nombreObjeto(arma)).join(' / ');
            return `<article class="tarjeta ficha-seleccion">
                <div class="retrato-seleccion">${spritesCombate[tipo]
                    ? `<img src="imagenes/${spritesCombate[tipo]}" alt="">`
                    : `<span class="icono" aria-hidden="true">${iconos[tipo]}</span>`}</div>
                <h2>${escapar(nombre(tipo))}</h2>
                <small>${vida} · ${base.pmMaximos} PC · Esquiva ${base.esquiva} · Crítico ${base.critico}</small>
                <small>${Object.entries(atributosBase).filter(([clave]) => clave in base)
                    .map(([clave, etiqueta]) => `${etiqueta} ${base[clave]}`).join(' · ')}</small>
                ${(historiasEnemigos[tipo]?.split('\n\n') ?? []).map(parrafo => `<p>${escapar(parrafo)}</p>`).join('')}
                <h3>Armas</h3>
                <p>${escapar(armas || armasNaturales[tipo])}</p>
                <h3>Ataques y habilidades</h3>
                ${listaHabilidadesEnemigo(habilidades)}
                ${pasivas.length ? `<h3>Pasivas</h3><ul>${pasivas.map(({ nombre: pasiva, descripcion }) =>
                    `<li><strong>${escapar(pasiva)}</strong> · ${escapar(descripcion)}</li>`).join('')}</ul>` : ''}
                <details class="detalle-seleccion botin-bestiario">
                    <summary>Botín al vencerlo</summary>
                    ${botin.probabilidad
                        ? `<p>${botin.garantizado ? 'Botín garantizado al vencerlo.' : `${botin.probabilidad} % de probabilidad de obtener botín aleatorio.`}</p>`
                        : botin.objetos.length ? '' : '<p>Sin botín al vencerlo.</p>'}
                    ${botin.objetos.length
                        ? `<ul role="list">${botin.objetos.map(objeto => `<li>${iconoObjeto(objeto)}${escapar(nombreObjeto(objeto))}</li>`).join('')}</ul>`
                        : ''}
                    ${botin.objetosCondicionales.length
                        ? '<p>La Poción dorada cae si no se la has robado y el Caballero Oscuro no la ha gastado.</p>'
                        : ''}
                </details>
                ${tipo === 'DRAGON' ? '<p>Se le puede robar el Pergamino de Dragón.</p>' : ''}
            </article>`;
        }).join('')}</div>`;
}

function barra(etiqueta, actual, maximo, clase = '') {
    return `<div class="barra" data-recurso="${etiqueta}"><span>${actual}/${maximo} ${etiqueta}</span>
        <progress class="${clase}" aria-label="${etiqueta}" value="${actual}" max="${maximo || 1}"></progress></div>`;
}

function etiquetasEstados(estados) {
    return Object.entries(estados).map(([estado, turnos]) =>
        `<small>${escapar(nombre(estado))}${estado === 'MARCA_ESPECTRAL' ? '' : ` · ${turnos} ${turnos === 1 ? 'turno' : 'turnos'}`}</small>`).join('');
}

function mostrarEstados(figura, estados) {
    const retrato = figura?.querySelector('.retrato-combate');
    if (!retrato) return;
    const indicador = retrato.querySelector('.indicador-turno');
    const anterior = retrato.querySelector('.estados-combate');
    if (indicador) retrato.append(indicador);
    anterior?.remove();
    const etiquetas = etiquetasEstados(estados);
    if (!etiquetas) return;
    const grupo = document.createElement('div');
    grupo.className = 'estados-combate';
    grupo.innerHTML = etiquetas;
    if (indicador) grupo.append(indicador);
    retrato.append(grupo);
}

function luchador(datos, { enCampamento = false, mostrarEquipo = enCampamento } = {}) {
    const turnoActual = !enCampamento && partida.orden[0] === datos.id;
    const indicarTurno = turnoActual && datos.pv > 0;
    const sprite = spriteCombatiente(datos);
    const imagen = sprite
        ? `<img class="sprite-combate" src="imagenes/${sprite}" alt="">`
        : `<span class="icono" aria-hidden="true">${iconos[datos.tipo]}</span>`;
    const estados = datos.pv > 0 ? etiquetasEstados(datos.estados) : '';
    const indicador = indicarTurno ? '<span class="indicador-turno" aria-hidden="true"></span>' : '';
    return `<article class="luchador ${enCampamento ? 'tarjeta ficha-grupo' : ''} ${datos.pv === 0 ? 'caido' : ''}" data-tipo="${datos.tipo}" data-combatiente="${datos.id}">
        <div class="figura-combate">
            <div class="retrato-combate">
                ${imagen}
                ${estados ? `<div class="estados-combate">${estados}${indicador}</div>` : indicador}
            </div>
        </div>
        <div class="${enCampamento ? 'datos-grupo' : `tarjeta ${turnoActual ? 'activo' : ''}`}">
            <h3><span>${nombre(datos.tipo)}</span></h3>
            ${enCampamento ? `<small>Nivel ${datos.nivel}</small>` : ''}
            ${barra('PV', datos.pv, datos.base.pvMaximos)}${barra('PC', datos.pm, datos.base.pmMaximos, 'magia')}
            ${enCampamento ? `<small>${datos.pv > 0 ? 'En pie' : 'Fuera de combate'}</small>` : ''}
            ${mostrarEquipo ? `<dl class="equipo-estado">
                ${Object.entries(ranurasEquipo).filter(([ranura]) => ranura !== 'DAGA_SECUNDARIA').map(([ranura, etiqueta]) => {
                    const izquierda = datos.tipo === 'PICARO' && ranura === 'ESCUDO';
                    const pieza = izquierda ? datos.equipo.DAGA_SECUNDARIA ?? datos.equipo.ESCUDO : datos.equipo[ranura];
                    return `<dt>${izquierda ? 'Mano izquierda' : etiqueta}</dt><dd>${escapar(pieza?.nombre ?? 'Sin equipar')}</dd>`;
                }).join('')}
            </dl>` : ''}
        </div>
    </article>`;
}

const iconosPorObjeto = {
    rifle_luz: 'armas/rifle_luz.png',
    sable_luz: 'armas/sable_luz.png',
    mono_combate: 'armaduras/mono_combate.png',
    aguijon_riscos: 'armas/daga_veneno.png',
    cetro_invierno: 'armas/cetro_invierno.png',
    cimitarra_draconica: 'armas/cimitarra.png',
    daga_curva: 'armas/daga_curva.png',
    espada_acero: 'armas/espadon_acero.png',
    espada_antigua: 'armas/espada_antigua.png',
    espada_maldita: 'armas/espada_maldita.png',
    espada_pesada: 'armas/espadon_pesado.png',
    espada_obsidiana: 'armas/espadon_obsidiana.png',
    hacha_espectral: 'armas/hacha_espectral.png',
    pocion_roja: 'pociones/pocion_roja.png',
    pocion_verde: 'pociones/pocion_verde.png',
    pocion_azul: 'pociones/pocion_azul.png',
    pocion_revitalizacion: 'pociones/pocion_dorada.png',
    pergamino_proyectil: 'pergaminos/proyectil_magico.png',
    pergamino_cura: 'pergaminos/cura.png',
    pergamino_cura_mayor: 'pergaminos/cura.png',
    pergamino_cura_grupal: 'pergaminos/cura.png',
    pergamino_cura_total: 'pergaminos/cura.png',
    pergamino_proteccion: 'pergaminos/proteccion_divina.png',
    pergamino_purificacion: 'pergaminos/cura.png',
    pergamino_regresion: 'pergaminos/proteccion_divina.png',
    pergamino_llamarada: 'pergaminos/llamarada.png',
    pergamino_ventisca: 'pergaminos/ventisca.png',
    pergamino_tormenta: 'pergaminos/tormenta_electrica.png',
    pergamino_meteorito: 'pergaminos/meteorito.png',
    pergamino_requiem_dragon: 'pergaminos/dragon.png',
    vara_avanzada: 'armas/vara_avanzada.png',
    baculo_clerigo: 'armas/vara_clerigo.png',
    vara_kryptoi: 'armas/vara_arcana.png',
    vara_mago: 'armas/vara_mago.png',
    baston_chaman: 'armas/vara_chaman.png',
    vara_osario: 'armas/vara_nigromante.png',
    vara_draconica: 'armas/vara_dragon.png',
    tunica_cazador: 'armaduras/tunica_cazador.png',
    coraza_runica: 'armaduras/armadura_runica.png',
    armadura_escarcha: 'armaduras/armadura_escarcha.png',
    capucha: 'armaduras/capucha_cazador.png',
    capucha_clerigo: 'armaduras/capucha_clerigo.png',
    capucha_ladron: 'armaduras/capucha_ladron.png',
    capucha_funeraria: 'armaduras/capucha_funeraria.png',
    botas: 'armaduras/botas.png',
    botas_reforzadas: 'armaduras/botas_reforzadas.png',
    botas_aladas: 'armaduras/botas_aladas.png',
    botas_pesadas: 'armaduras/botas_pesadas.png',
    calzado_ligero: 'armaduras/calzado_ligero.png',
    guantes: 'armaduras/guantes.png',
    guantes_reforzados: 'armaduras/guantes_reforzados.png',
    casco: 'armaduras/yelmo.png',
    casco_oscuro: 'armaduras/yelmo.png',
    yelmo_espectral: 'armaduras/yelmo.png',
    escudo: 'armaduras/escudo.png',
    escudo_antiguo: 'armaduras/escudo_esqueleto.png',
    escudo_magico: 'armaduras/escudo_magico.png',
    sombrero_mago: 'armaduras/sombrero_mago.png',
    tunica_mago: 'armaduras/tunica_mago.png',
    tunica_archimago: 'armaduras/tunica_archimago.png',
    sombrero_archimago: 'armaduras/sombrero_archimago.png',
    tunica_clerigo: 'armaduras/tunica_clerigo.png',
    tunica_ladron: 'armaduras/tunica_ladron.png',
    tunica_chaman: 'armaduras/tunica_mago.png'
};

const iconosPorFamilia = {
    ESPADA: 'armas/espada.png',
    DAGA: 'armas/daga.png',
    ARCO: 'armas/arco.png',
    BALLESTA: 'armas/ballesta.png',
    GARROTE: 'armas/garrote.png',
    VARA: 'armas/vara_mago.png',
    RIFLE: iconosPorObjeto.rifle_luz,
    SABLE: iconosPorObjeto.sable_luz
};

const iconosPorCategoria = {
    ARMADURAS: 'armaduras/armadura.png'
};

function iconoObjeto(objeto, calidadIcono = objeto.calidad) {
    const ruta = iconosPorObjeto[objeto.codigo] ?? iconosPorFamilia[objeto.familiaArma]
        ?? iconosPorCategoria[objeto.categoria];
    const calidad = escapar(calidadIcono ?? 'SIN_CALIDAD');
    if (objeto.codigo === 'hacha_espectral') {
        return `<object class="icono-objeto" data-calidad="${calidad}" data="imagenes/${ruta}" type="image/png" aria-hidden="true">🪓</object>`;
    }
    if (!ruta) return `<span class="icono-objeto" data-calidad="${calidad}" aria-hidden="true"></span>`;
    return `<img class="icono-objeto" data-calidad="${calidad}" src="imagenes/${ruta}?v=consumibles-44" alt="" width="40" height="40">`;
}

function iconoAtaque(arma, basico) {
    if (!arma) return '';
    if (!basico) return iconoObjeto(arma);
    if (arma.familiaArma === 'HACHA') {
        return '<span class="icono-objeto icono-hacha" data-calidad="SIN_CALIDAD" aria-hidden="true">🪓</span>';
    }
    const ruta = iconosPorFamilia[arma.familiaArma];
    return ruta ? `<img class="icono-objeto" data-calidad="SIN_CALIDAD" src="imagenes/${ruta}?v=consumibles-44" alt="" width="40" height="40">` : '';
}

const nombrePergaminoDragon = 'Pergamino de Dragón';
const nombrePocionDorada = 'Poción dorada';

function nombreObjeto(objeto) {
    if (objeto.codigo === 'pergamino_requiem_dragon') return nombrePergaminoDragon;
    if (objeto.codigo === 'pocion_revitalizacion') return nombrePocionDorada;
    return objeto.nombre;
}

const etiquetasCombate = { ataque_basico: 'Ataque básico', defender: 'Defenderse', bola_fuego: 'Bola de fuego',
        interceptar: 'Interceptar', golpe_interceptado: 'Se interpone para proteger a',
        fuego_chaman: 'Bola de fuego', aliento_fuego: 'Aliento de fuego', barrido: 'Ataque de área', robar: 'Robar',
        corte: 'Corte amplio', estocada_precisa: 'Tajo certero', tajo_demoledor: 'Tajo demoledor',
        corte_ultratumba: 'Corte de ultratumba', filo_maldicion: 'Filo de la maldición',
        estocada_rapida: 'Estocada rápida', puntada_traicionera: 'Puntada traicionera', corte_al_tendon: 'Corte al tendón', sangria_ritual: 'Sangría ritual',
        impacto: 'Impacto contundente',
        flecha_de_alcance: 'Flecha de largo alcance', pulso: 'Descarga arcana', descarga_astral: 'Descarga astral',
        eco_de_la_tormenta: 'Eco de la tormenta',
        flechazo_goblin: 'Flechazo goblin', flecha_envenenada: 'Flecha envenenada', veneno: 'Veneno', quemadura: 'Quemadura',
        preparar_furia_animal: 'Prepara Furia animal', furia_animal: 'Furia animal', furia_interrumpida: 'Furia animal interrumpida',
        descarga_funebre: 'Descarga fúnebre', reanimar: 'Reanimar', puno_de_piedra: 'Puño de piedra',
        preparar_onda_runica: 'Prepara Onda rúnica', onda_runica: 'Onda rúnica',
        tajo_espectral: 'Tajo espectral', marcar_sentencia: 'Marca espectral', sentencia_espectral: 'Sentencia espectral',
        barrido_espectral: 'Barrido espectral',
        preparar_incendio_ceniza: 'Prepara Incendio de ceniza', incendio_ceniza: 'Incendio de ceniza',
        tajo_draconico: 'Tajo dracónico', corte_escamas: 'Corte de escamas', virote_draconico: 'Virote dracónico',
        virote_perforante: 'Virote perforante', virote_rompeescamas: 'Virote rompeescamas',
        aguijonazo: 'Aguijonazo', picado: 'Picado', preparar_nube: 'Prepara Nube ponzoñosa', nube_ponzonosa: 'Nube ponzoñosa',
        garra_helada: 'Garra helada', lanza_hielo: 'Lanza de hielo', preparar_aliento_glacial: 'Prepara Aliento glacial',
        aliento_glacial: 'Aliento glacial', coletazo_obsidiana: 'Coletazo de obsidiana', aliento_magma: 'Aliento de magma',
        preparar_derrumbe: 'Prepara Derrumbe',
        derrumbe: 'Derrumbe', garra_ancestral: 'Garra ancestral', aliento_ancestral: 'Aliento ígneo ancestral',
        aliento_gelido_ancestral: 'Aliento gélido ancestral',
        preparar_ruptura: 'Prepara Ruptura del vínculo', ruptura_vinculo: 'Ruptura del vínculo',
        mordida_colmillo: 'Mordida de colmillo', eco_draconico: 'Eco dracónico',
        filo_matadragones: 'Filo matadragones', congelacion: 'Congelación', punzada_venenosa: 'Punzada venenosa',
        'Réquiem del Dragón': nombrePergaminoDragon, 'Poción de revitalización': nombrePocionDorada };
function esDialogo(evento) {
    return evento.habilidad.startsWith('dialogo_');
}

function textoEvento(evento, mostrarResultado = true) {
    const actor = nombre(evento.tipoActor);
    const objetivo = nombre(evento.tipoObjetivo);
    if (esDialogo(evento)) {
        const hablante = evento.tipoActor === 'GOLEM_RUNICO' ? 'Golem' : actor;
        return `${hablante}: ${evento.nombreHabilidad}`;
    }
    if (evento.habilidad === 'traslado_azrath') {
        if (!mostrarResultado) return `${actor} · ${nombrePergaminoDragon} → Azrath.`;
        return `${actor} invierte la invocación de Azrath con el Pergamino de Dragón. Azrath pierde ${evento.danio} PV y el vínculo arrastra al grupo a su reino.`;
    }
    if (evento.habilidad === 'llegan_draconianos') return 'Los dos guerreros draconianos se incorporan al combate.';
    if (evento.habilidad === 'golpe_interceptado') return `${actor} se interpone para proteger a ${objetivo}.`;
    const accion = evento.nombreHabilidad ?? etiquetasCombate[evento.habilidad] ?? evento.habilidad.replaceAll('_', ' ');
    const destino = evento.actor === evento.objetivo ? '' : ` → ${objetivo}`;
    if (!mostrarResultado) return `${actor} · ${accion}${destino}.`;
    const detalles = [];
    if (evento.habilidad === 'robar') {
        detalles.push(evento.objetoRobado ? `roba ${nombreObjeto(evento.objetoRobado)}` : 'intento fallido');
    }
    if (evento.esquivado) detalles.push(`${objetivo} esquiva`);
    if (evento.danio) detalles.push(`${evento.danio} de daño${evento.critico ? ' crítico' : ''}`);
    if (evento.curacion) detalles.push(`+${evento.curacion} PV`);
    if (evento.curacionActor) detalles.push(`${actor} recupera ${evento.curacionActor} PV`);
    if (evento.magiaRecuperada) detalles.push(`+${evento.magiaRecuperada} PC`);
    return [`${actor} · ${accion}${destino}`, ...detalles].join(' · ') + '.';
}

function historial(enCombate = false, abierto = false) {
    const eventos = partida.historial.slice().reverse();
    return `<details class="${enCombate ? 'historial-combate' : 'panel'}"${abierto ? ' open' : ''}><summary>Historial de combate (${eventos.length})</summary>
        <ol class="registro">${eventos.map(evento =>
            `<li>${evento.turno} · ${escapar(textoEvento(evento))}</li>`).join('')}</ol></details>`;
}

function textoSiguientesTurnos(turnos) {
    if (!turnos.length) return '';
    return `Siguientes: ${turnos.map(({ nombre, esHeroe }) =>
        `<span data-bando="${esHeroe ? 'heroe' : 'enemigo'}">${escapar(nombre)}</span>`).join(' / ')}`;
}

function siguientesTurnos(estado = partida, incluirActual = false) {
    const heroes = new Set(estado.heroes.map(heroe => heroe.id));
    const vivos = estado.heroes.concat(estado.enemigos).filter(combatiente => combatiente.pv > 0);
    const combatientes = new Map(vivos.map(combatiente => [combatiente.id, {
        nombre: nombre(combatiente.tipo),
        velocidadBase: combatiente.base.velocidad + (combatiente.modificadoresEquipo?.velocidad ?? 0),
        turnosRalentizado: Math.max(combatiente.estados.RALENTIZACION ?? 0, combatiente.estados.QUEMADO ?? 0)
    }]));
    const velocidad = id => {
        const datos = combatientes.get(id);
        return Math.max(1, datos.velocidadBase - (datos.turnosRalentizado > 0 ? 4 : 0));
    };
    let pendientes = estado.orden.filter(id => combatientes.has(id));
    const siguientes = [];
    for (let turno = 0; turno <= 4; turno++) {
        if (!pendientes.length) pendientes = [...combatientes.keys()].sort((a, b) => velocidad(b) - velocidad(a));
        const id = pendientes.shift();
        const datos = combatientes.get(id);
        if (incluirActual || turno > 0) siguientes.push({ nombre: datos.nombre, esHeroe: heroes.has(id) });
        if (datos.turnosRalentizado > 0) datos.turnosRalentizado--;
    }
    return siguientes;
}

function agruparConsumibles(objetos) {
    const grupos = new Map();
    return objetos.flatMap(objeto => {
        if (!objeto.efecto) return [{ objeto, cantidad: 1 }];
        const existente = grupos.get(objeto.codigo);
        if (existente) {
            existente.cantidad++;
            return [];
        }
        const grupo = { objeto, cantidad: 1 };
        grupos.set(objeto.codigo, grupo);
        return [grupo];
    });
}

function nombreConCantidad(objeto, cantidad) {
    return nombreObjeto(objeto) + (cantidad > 1 ? ` ×${cantidad}` : '');
}

function puedeRecibirPocion(heroe, efecto) {
    if (efecto.tipo === 'REVITALIZACION') return heroe.pv === 0;
    return heroe.pv > 0 && ((efecto.cantidad > 0 && heroe.pv < heroe.base.pvMaximos)
        || (efecto.magia > 0 && heroe.pm < heroe.base.pmMaximos));
}

function menuAcciones(actor) {
    const aliados = partida.devoradorDeReyes ? partida.enemigos : partida.heroes;
    const rivales = partida.devoradorDeReyes ? partida.heroes : partida.enemigos;
    const armaEquipada = actor.equipo?.ARMAS;
    const escudoEquipado = actor.equipo?.ESCUDO;
    const especial = actor.equipo?.DAGA_SECUNDARIA ? 'especial_dagas_dobles' : armaEquipada?.habilidad?.id;
    const consumibles = agruparConsumibles(partida.inventario.filter(objeto => objeto.efecto));
    const aliadosCaidos = partida.heroes.filter(heroe => heroe.pv === 0);
    const dragonesVivos = partida.enemigos.filter(enemigo => partida.ronda !== 16 && enemigo.tipo === 'DRAGON' && enemigo.pv > 0);
    const objetivosRobo = new Set(partida.objetivosRobo ?? []);
    const habilidades = partida.habilidades.map(habilidad => ({ ...habilidad, texto: `${habilidad.nombre} · ${habilidad.costePm} PC`,
        avisoBloqueo: habilidad.id === 'robar' && !objetivosRobo.size ? 'Sin objetivos con botín'
            : partida.dificultad !== 'PRUEBAS' && habilidad.costePm > actor.pm ? 'PC insuficientes' : '' }));
    const objetos = consumibles.map(({ objeto, cantidad }) => {
        const { tipo, objetivo } = objeto.efecto;
        const avisoBloqueo = partida.dificultad !== 'PRUEBAS' && actor.base.inteligencia < objeto.inteligenciaMinima ? 'INT insuficiente'
            : tipo === 'REVITALIZACION' && !aliadosCaidos.length ? 'Sin aliados caídos'
            : tipo === 'POCION' && !partida.heroes.some(heroe => puedeRecibirPocion(heroe, objeto.efecto)) ? 'Sin aliados que necesiten recuperarse'
            : tipo === 'ANIQUILAR_DRAGON' && !dragonesVivos.length ? 'Requiere al dragón' : '';
        const id = `consumible:${objeto.codigo}`;
        return { id, objetivo, objeto, avisoBloqueo,
            texto: nombreConCantidad(objeto, cantidad), descripcion: describir(objeto) };
    });
    const objetivos = accion => accion.id === 'robar' ? partida.enemigos.filter(enemigo => objetivosRobo.has(enemigo.id))
        : accion.objeto?.efecto.tipo === 'ANIQUILAR_DRAGON' ? dragonesVivos
        : accion.objeto?.efecto.tipo === 'POCION' ? partida.heroes.filter(heroe => puedeRecibirPocion(heroe, accion.objeto.efecto))
        : accion.objetivo === 'ALIADO_CAIDO' ? aliadosCaidos
        : accion.objetivo === 'ENEMIGO' ? rivales.filter(enemigo => enemigo.pv > 0)
        : accion.objetivo === 'ALIADO' ? aliados.filter(heroe => heroe.pv > 0) : [];
    const botonAccion = accion => {
        const basico = accion.id === 'ataque_basico';
        const icono = basico || accion.id === especial ? iconoAtaque(armaEquipada, basico)
            : accion.id === 'defender' && escudoEquipado ? iconoObjeto(escudoEquipado) : '';
        const abierta = accion.id === accionElegida && !accion.avisoBloqueo;
        const descripcion = accion.descripcion + (accion.id === 'robar'
            ? ` Probabilidad de éxito: ${actor.probabilidadRobo} %. Una probabilidad mayor favorece el equipo de calidad superior.` : '');
        const atributos = `data-habilidad="${escapar(accion.id)}" data-objeto="${escapar(accion.objeto?.id ?? '')}"`;
        const titulo = escapar(`${accion.texto} — ${accion.avisoBloqueo || descripcion}`);
        if (accion.objetivo === 'PROPIO') {
            return boton(accion.texto, 'ejecutar-accion', actor.id,
                `${atributos} title="${titulo}" ${accion.avisoBloqueo ? 'disabled' : ''}`, icono);
        }
        const grupo = accion.objetivo === 'ENEMIGOS' ? 'Todos los enemigos'
            : accion.objetivo === 'ALIADOS' ? 'Todo el grupo' : accion.objetivo === 'TODOS' ? 'Ambos bandos' : '';
        const destinos = () => grupo ? boton(grupo, 'ejecutar-accion', '', atributos)
            : objetivos(accion).map(objetivo => boton(
                `${nombre(objetivo.tipo)} · ${objetivo.pv} PV`, 'ejecutar-accion', objetivo.id, atributos)).join('');
        return `<div class="opcion-combate">
            ${boton(accion.texto, 'elegir-accion', accion.id,
                `aria-expanded="${abierta}" title="${titulo}" ${accion.avisoBloqueo ? 'disabled' : ''}`, icono)}
            ${abierta ? `<div class="objetivos-accion" role="group" aria-label="Objetivos">
                <small>${escapar(descripcion)}</small>${destinos()}</div>` : ''}
        </div>`;
    };
    const basicas = habilidades.filter(accion => ['ataque_basico', 'defender'].includes(accion.id));
    const arma = habilidades.filter(accion => accion.id === especial);
    const propias = habilidades.filter(accion => !basicas.includes(accion) && accion.id !== especial);
    return `<div class="columna-acciones">${basicas.map(botonAccion).join('')}</div>
        <div class="columna-acciones">${propias.map(botonAccion).join('')}</div>
        <div class="columna-acciones">${arma.map(botonAccion).join('')}
            ${partida.devoradorDeReyes ? '' : `<div class="opcion-combate">
                ${boton('Objetos', 'objetos-combate', '', `aria-expanded="${objetosAbiertos}"`)}
                ${objetosAbiertos ? `<div class="columna-acciones objetos-combate" role="group" aria-label="Objetos disponibles">
                    ${objetos.map(botonAccion).join('') || '<small>No tienes objetos utilizables.</small>'}</div>` : ''}
            </div>`}
        </div>`;
}

function dialogoDeApertura(estado) {
    const indice = estado.historial.findLastIndex(evento =>
        evento.turno >= estado.primerTurnoCombate && evento.habilidad === 'dialogo_inicio');
    if (indice < 0) return null;
    const cierre = estado.historial.slice(indice + 1).find(evento =>
        !esDialogo(evento) && !['veneno', 'quemadura', 'llegan_draconianos', 'golpe_interceptado',
            'furia_interrumpida'].includes(evento.habilidad));
    const controlados = estado.devoradorDeReyes ? estado.enemigos : estado.heroes;
    const enemigoPrimero = !!cierre && !controlados.some(combatiente => combatiente.id === cierre.actor);
    return { dialogo: estado.historial[indice], cierre, enemigoPrimero };
}

function mostrarCombate() {
    observarNombresCombate.disconnect();
    observarTextosAtaque.disconnect();
    const actor = (partida.devoradorDeReyes ? partida.enemigos : partida.heroes)
        .find(combatiente => combatiente.id === partida.orden[0]);
    if (!actor) return;
    const ultimoTurno = partida.historial.findLast(evento => !esDialogo(evento))?.turno;
    const eventosUltimoTurno = ultimoTurno >= partida.primerTurnoCombate
        ? partida.historial.filter(evento => evento.turno === ultimoTurno && !esDialogo(evento))
        : [];
    const acciones = agruparAcciones(eventosUltimoTurno);
    const introduccion = dialogoDeApertura(partida);
    const aperturaVisible = introduccion && !introduccion.cierre;
    const textoAviso = aperturaVisible ? textoEvento(introduccion.dialogo) : textoAccion(acciones.at(-1), acciones.at(-2));
    const escenario = partida.devoradorDeReyes ? 3 : Math.ceil(partida.ronda / 5);
    const historialAbierto = juego.querySelector('.historial-combate')?.open;
    juego.innerHTML = `<div class="bandos escenario" data-escenario="${escenario}">
            <div class="ultima-accion${aperturaVisible ? ' dialogo-combate' : ''}" role="status" aria-label="Mensaje de combate">${escapar(textoAviso)}</div>
            <section class="rejilla bando-enemigos" aria-label="Enemigos">${partida.enemigos.map(enemigo => luchador(enemigo)).join('')}</section>
            <section class="rejilla bando-heroes" aria-label="Héroes">${partida.heroes.map(heroe => luchador(heroe)).join('')}</section>
        </div>
        <section class="panel acciones" aria-label="Acciones disponibles">
            <div class="controles-combate">
                <div class="turnos-combate">
                    <p class="orden">
                        <span class="turno-actual" data-bando="${partida.devoradorDeReyes ? 'enemigo' : 'heroe'}">Turno de <strong>${nombre(actor.tipo)}</strong></span>
                        <span class="turnos-siguientes">${textoSiguientesTurnos(siguientesTurnos())}</span>
                    </p>
                    ${historial(true, historialAbierto)}
                </div>
                <div class="menu-acciones">${menuAcciones(actor)}</div>
            </div>
        </section>`;
    juego.querySelectorAll('.escenario .luchador h3').forEach(titulo => observarNombresCombate.observe(titulo));
    juego.querySelectorAll('.espacio-texto-ataque').forEach(espacio => observarTextosAtaque.observe(espacio));
    for (const combatiente of partida.heroes.concat(partida.enemigos)) {
        if (combatiente.pv === 0) {
            const figura = juego.querySelector(`[data-combatiente="${combatiente.id}"] .figura-combate`);
            void mostrarSpriteCombatiente(combatiente, figura);
        } else {
            void cargarSpriteDerrotado(spriteCombatiente(combatiente), true);
        }
    }
}

function actualizarMenuAcciones(accion, valor) {
    const actor = (partida.devoradorDeReyes ? partida.enemigos : partida.heroes)
        .find(combatiente => combatiente.id === partida.orden[0]);
    const menu = juego.querySelector('.menu-acciones');
    const desplazamientoObjetos = menu.querySelector('.objetos-combate')?.scrollTop ?? 0;
    observarTextosAtaque.disconnect();
    menu.innerHTML = menuAcciones(actor);
    menu.querySelectorAll('.espacio-texto-ataque').forEach(espacio => observarTextosAtaque.observe(espacio));
    const objetos = menu.querySelector('.objetos-combate');
    if (objetos) objetos.scrollTop = desplazamientoObjetos;
    const boton = menu.querySelector(`[data-accion="${accion}"][data-valor="${CSS.escape(valor)}"]`);
    boton?.focus({ preventScroll: true });
    if (objetos?.contains(boton)) {
        boton.parentElement.scrollIntoView({ block: 'nearest' });
    }
}

function describir(objeto) {
    const bonos = Object.entries(objeto.bonificaciones).filter(([, valor]) => valor !== 0)
        .map(([clave, valor]) => `${valor > 0 ? '+' : ''}${valor} ${atributos[clave]}`).join(' · ');
    if (!objeto.efecto) return bonos;
    const {tipo, objetivo, cantidad, magia, proteccion} = objeto.efecto;
    const grupo = objetivo === 'ENEMIGOS' ? ' a todos los enemigos' : objetivo === 'ALIADOS' ? ' a todos los aliados vivos' : '';
    if (tipo === 'DANIO') return `${cantidad} de daño mágico${objeto.efecto.escarcha ? ' de hielo' : ''}${grupo}${objeto.efecto.incendiario ? ' · Puede causar quemaduras' : ''}${objeto.efecto.escarcha ? ' · Aplica Escarcha durante dos turnos (+4 PC a las habilidades de pago)' : ''}`;
    if (tipo === 'ANIQUILAR_DRAGON') return ['EXPERTO', 'PRUEBAS'].includes(partida.dificultad)
        ? 'Reduce a la mitad los PV restantes de Azrath e invierte su invocación.' : 'Derrota al dragón de un solo golpe.';
    if (tipo === 'REVITALIZACION') return `Revive a un héroe caído con el ${cantidad} % de sus PV máximos.`;
    if (tipo === 'PROTECCION') return `${proteccion} % de reducción durante 2 turnos${grupo}`;
    if (tipo === 'PURIFICACION') return `Elimina Veneno, Quemadura y Escarcha de un aliado vivo y le da inmunidad a los tres durante ${cantidad} turnos.`;
    if (tipo === 'REGRESION') return 'Elimina todos los estados temporales de ambos bandos, incluidas las protecciones, las marcas y las preparaciones de ataque.';
    if (tipo === 'CURA_TOTAL') return `Recupera ${cantidad} % de PV máximos`;
    return [cantidad ? `+${cantidad} PV${grupo}` : '', magia ? `+${magia} PC` : ''].filter(Boolean).join(' · ');
}

function describirEfectosDeEquipo(objeto) {
    return [
        objeto.bonoMaximoFuriaMaldita && 'Furia maldita · Cada 1 % de PV perdidos da al portador un 1 % más de daño físico.',
        objeto.filoFantasma && 'Filo fantasma (pasiva) · Los ataques de esta hacha ignoran la DEF y la RES del objetivo.',
        objeto.bonoDanioContraDragones > 0 && `Azote de dragones (pasiva) · +${objeto.bonoDanioContraDragones} % de daño directo contra dragones mientras el arma esté equipada, incluidos los pergaminos ofensivos.`,
        objeto.bonoRobo && `+${objeto.bonoRobo} puntos porcentuales de probabilidad de robo.`,
        objeto.resistenciaFuego && `−${objeto.resistenciaFuego} % de daño de fuego recibido.`,
        objeto.resistenciaEstados && `−${objeto.resistenciaEstados} % de probabilidad de sufrir estados alterados causados por enemigos.`,
        objeto.inmuneEscarcha && 'Inmunidad a Escarcha.',
        objeto.ranura === 'ESCUDO' && 'Requiere un arma de una mano. Con escudo, Defenderse reduce el daño físico un 65 % e Interceptar reduce el daño del golpe un 65 %.',
        objeto.codigo === 'escudo_magico' && 'Defenderse reduce también el daño mágico un 40 %.'
    ].filter(Boolean);
}

function articulo(objeto, controles, detalle = '', cantidad = 1, { desplegable = false } = {}) {
    const clases = objeto.clasesCompatibles?.map(nombre).join(', ') || 'Todos';
    const ranura = ranurasEquipo[objeto.ranura];
    const familia = objeto.familiaArma === 'ESPADA' && objeto.dosManos ? 'Espadón' : familiasArma[objeto.familiaArma];
    const tipoEquipo = objeto.ranura === 'ARMAS' ? (familia ? `Arma - ${familia}` : ranura)
        : ranura && `Equipamiento - ${ranura}`;
    const exigeAtributos = partida.dificultad !== 'PRUEBAS';
    const requisitos = [exigeAtributos && objeto.fuerzaMinima && `FUE base ${objeto.fuerzaMinima}`,
        exigeAtributos && objeto.inteligenciaMinima && `INT base ${objeto.inteligenciaMinima}`].filter(Boolean).join(' · ');
    const titulo = escapar(nombreConCantidad(objeto, cantidad));
    const icono = iconoObjeto(objeto);
    const descripcion = escapar(describir(objeto));
    const habilidad = objeto.habilidad && `<strong>${escapar(objeto.habilidad.nombre)}</strong> · ${objeto.habilidad.costePm} PC`;
    const descripcionHabilidad = objeto.habilidad && `<small>${escapar(objeto.habilidad.descripcion)}</small>`;
    const informacion = `
        ${objeto.ranura ? `<small>${escapar(clases)}</small>` : ''}
        ${tipoEquipo ? `<small>${tipoEquipo}${objeto.dosManos && objeto.familiaArma !== 'VARA' ? ' · Dos manos' : ''}</small>` : ''}
        ${objeto.fijo ? '<small>Equipamiento fijo</small>' : ''}
        ${descripcion ? `<small>${descripcion}</small>` : ''}
        ${requisitos ? `<small>Requisitos · ${requisitos}</small>` : ''}
        ${describirEfectosDeEquipo(objeto).map(efecto => `<small>${escapar(efecto)}</small>`).join('')}
        ${habilidad ? `<details class="habilidad-arma"><summary>${habilidad}</summary>${descripcionHabilidad}</details>` : ''}
        ${detalle}`;
    const acciones = controles ? `<div class="fila">${controles}</div>` : '';
    if (desplegable) {
        return `<article class="tarjeta articulo articulo-desplegable">
            <details class="detalles-equipo">
                <summary><span class="cabecera-objeto">${icono}<span class="titulo-objeto">${titulo}</span></span></summary>
                <div class="informacion-equipo">${informacion}</div>
            </details>
            ${acciones}
        </article>`;
    }
    return `<article class="tarjeta articulo"><div class="cabecera-objeto">${icono}<h3>${titulo}</h3></div>
        ${informacion}${acciones}</article>`;
}

function comparacion(objeto, heroe) {
    if (!objeto.ranura) return '';
    const equipado = heroe.equipo[objeto.ranura];
    const diferencias = Object.entries(objeto.bonificaciones).map(([clave, cantidad]) =>
        [clave, cantidad - (equipado?.bonificaciones[clave] ?? 0)]).filter(([, cantidad]) => cantidad)
        .map(([clave, cantidad]) => `${cantidad > 0 ? '+' : ''}${cantidad} ${atributos[clave]}`).join(' · ');
    return `<small>${escapar(equipado ? `Frente a ${equipado.nombre}` : 'Ranura vacía')} · ${diferencias || 'Mismos atributos'}</small>`;
}

function mostrarCampamento() {
    const inicial = partida.estado === 'CAMPAMENTO_INICIAL';
    const permiteTodos = panel === 'equipo';
    const vistaDeGrupo = permiteTodos && todosLosHeroes;
    const heroe = partida.heroes.find(jugador => jugador.id === heroeElegido) ?? partida.heroes[0];
    heroeElegido = heroe.id;
    const selector = `<div class="fila"><label>Héroe <select id="heroe">
        ${permiteTodos ? `<option value="TODOS"${vistaDeGrupo ? ' selected' : ''}>Todos</option>` : ''}
        ${partida.heroes.map(jugador =>
        `<option value="${jugador.id}" ${!vistaDeGrupo && jugador.id === heroe.id ? 'selected' : ''}>${nombre(jugador.tipo)}${panel === 'nivel' && jugador.puntos ? ` · ${etiquetaPuntos(jugador.puntos)}` : ''}</option>`).join('')}</select></label></div>`;
    const puntosPendientes = partida.heroes.reduce((total, jugador) => total + jugador.puntos, 0);
    const equipoCompatible = objeto => {
        if (heroe.tipo === 'FORASTERO' && !objeto.clasesCompatibles?.includes('FORASTERO')) return false;
        if (objeto.clasesCompatibles?.length && !objeto.clasesCompatibles.includes(heroe.tipo)) return false;
        const arma = heroe.equipo.ARMAS;
        if (objeto.ranura === 'ESCUDO' && (!arma || arma.dosManos)) return false;
        return partida.dificultad === 'PRUEBAS'
            || heroe.base.fuerza >= objeto.fuerzaMinima && heroe.base.inteligencia >= objeto.inteligenciaMinima;
    };
    const mostrarObjeto = objeto => !objeto.ranura || equipoCompatible(objeto);
    const pestanasCategorias = (activa, enTienda = false, apartados = categorias) => `<div class="pestanas">${(enTienda ? apartados : ['TODOS', ...apartados]).map(apartado =>
        boton(apartado === 'TODOS' ? 'Todos' : nombre(apartado), 'categoria', apartado, `aria-pressed="${activa === apartado}"`)).join('')}
        ${enTienda ? boton('Vender', 'categoria', 'VENDER', `aria-pressed="${activa === 'VENDER'}"`) : ''}</div>`;
    const controlesEquipar = objeto => {
        const puedeSerSecundaria = heroe.tipo === 'PICARO' && objeto.familiaArma === 'DAGA'
            && heroe.equipo.ARMAS?.familiaArma === 'DAGA';
        const botones = boton(puedeSerSecundaria ? 'Equipar como principal' : 'Equipar', 'equipar', objeto.id)
            + (puedeSerSecundaria ? boton('Equipar como secundaria', 'equipar', objeto.id, 'data-ranura="DAGA_SECUNDARIA"') : '');
        const avisos = (heroe.equipo.ESCUDO && (objeto.dosManos || puedeSerSecundaria)
                ? `<small>${puedeSerSecundaria ? 'Al equipar como secundaria, el' : 'El'} escudo volverá al inventario.</small>` : '')
            + (heroe.equipo.DAGA_SECUNDARIA && (objeto.ranura === 'ESCUDO' || objeto.ranura === 'ARMAS' && objeto.familiaArma !== 'DAGA')
                ? '<small>La daga secundaria volverá al inventario.</small>' : '');
        return { botones, avisos };
    };
    const listadoInventario = (activa, apartados, ficha) => {
        const objetos = partida.inventario.filter(objeto =>
            apartados.includes(objeto.categoria) && (activa === 'TODOS' || objeto.categoria === activa));
        return `${pestanasCategorias(activa, false, apartados)}<div class="rejilla-objetos">${agruparConsumibles(objetos).map(({ objeto, cantidad }) =>
            ficha(objeto, cantidad)
        ).join('') || '<p class="ayuda">No hay objetos de esta categoría en el inventario.</p>'}</div>`;
    };
    const listadoEquipo = () => listadoInventario(categoriasInventario.equipo, ['ARMAS', 'ARMADURAS'], objeto => {
        if (vistaDeGrupo) return articulo(objeto, '');
        if (!equipoCompatible(objeto)) return articulo(objeto, '', '<small>Este héroe no puede equiparlo.</small>');
        const { botones, avisos } = controlesEquipar(objeto);
        return articulo(objeto, botones + avisos, comparacion(objeto, heroe));
    });
    const fichaConsumible = (objeto, cantidad) => {
        if (objeto.categoria !== 'POCIONES') return articulo(objeto, '', '', cantidad);
        const abierta = pocionAbierta === objeto.id;
        const destinos = partida.heroes.filter(jugador => puedeRecibirPocion(jugador, objeto.efecto));
        const usar = boton('Usar', 'elegir-pocion', objeto.id,
            `aria-expanded="${abierta}" ${destinos.length ? '' : 'disabled'}`);
        const objetivos = abierta && destinos.length ? `<div class="objetivos-accion objetivos-pocion" role="group" aria-label="Objetivos">
            ${destinos.map(jugador => `<button type="button" class="objetivo-pocion" data-accion="pocion"
                data-valor="${escapar(jugador.id)}" data-objeto="${escapar(objeto.id)}">
                <span>${escapar(nombre(jugador.tipo))}</span>
                ${objeto.efecto.cantidad > 0 ? `<small>${jugador.pv}/${jugador.base.pvMaximos} PV</small>` : ''}
                ${objeto.efecto.magia > 0 ? `<small>${jugador.pm}/${jugador.base.pmMaximos} PC</small>` : ''}
            </button>`).join('')}</div>` : '';
        return articulo(objeto, usar + objetivos, '', cantidad);
    };
    let contenido;
    if (panel === 'recompensas') {
        const recompensa = partida.recompensa;
        const { desgloseOro } = recompensa;
        contenido = `<h2>Ronda ${partida.ronda} superada</h2>
            <p><strong>+${recompensa.oro} MO</strong> · +${recompensa.experiencia} EXP por héroe superviviente</p>
            <details class="detalle-seleccion">
                <summary>Desglose de MO</summary>
                ${partida.oroIlimitado ? '<p class="ayuda">En Pruebas el oro es ilimitado y las rondas no añaden monedas.</p>'
                    : desgloseOro ? `<ul class="ayuda">
                    <li>Base de la ronda · ${desgloseOro.base} MO</li>
                    <li>Supervivientes (${recompensa.supervivientes}) · +${desgloseOro.bonoSupervivientes} MO</li>
                    <li>Acciones (${recompensa.turnos}) · −${desgloseOro.costeAcciones} MO</li>
                    <li>Consumibles usados (${recompensa.consumibles}) · −${desgloseOro.costeConsumibles} MO</li>
                    <li>Mínimo garantizado · ${desgloseOro.minimo} MO</li>
                    </ul>` : ''}
                ${partida.oroIlimitado || !desgloseOro ? `<p class="ayuda">${recompensa.turnos} acciones · ${recompensa.supervivientes} supervivientes · ${recompensa.consumibles} consumibles usados</p>` : ''}
            </details>
            ${heroesQueSubieron.length ? `<p role="status"><strong>${heroesQueSubieron.map(jugador =>
                `${nombre(jugador.tipo)} sube al nivel ${jugador.nivel}`).join(' · ')}</strong></p>` : ''}
            <h3>Botín</h3><div class="rejilla-objetos">${agruparConsumibles(partida.botin)
                .map(({ objeto, cantidad }) => articulo(objeto, boton('Recoger', 'recoger', objeto.id), '', cantidad)).join('')
                || '<p class="ayuda">No queda botín por recoger.</p>'}</div>`;
    } else if (panel === 'estado') {
        contenido = `<div class="rejilla estado-equipo">${partida.heroes.map(heroe => luchador(heroe, { enCampamento: true })).join('')}</div>`;
    } else if (panel === 'inventario') {
        contenido = `<h2>Inventario</h2>${listadoInventario(categoriasInventario.inventario, ['POCIONES', 'PERGAMINOS'], fichaConsumible)}`;
    } else if (panel === 'equipo' && vistaDeGrupo) {
        contenido = listadoEquipo();
    } else if (panel === 'equipo') {
        const posiciones = (heroe.tipo === 'FORASTERO' ? ['ARMAS', 'ARMADURAS']
            : ['CABEZA', 'ARMAS', 'ARMADURAS', 'GUANTES', 'ESCUDO', 'BOTAS'])
            .filter(ranura => ranura !== 'ESCUDO' || clasesConEscudo.includes(heroe.tipo));
        contenido = `<div class="rejilla-equipamiento">${posiciones.map(ranura => {
            const izquierda = ranura === 'ESCUDO' && heroe.tipo === 'PICARO';
            const equipada = izquierda && heroe.equipo.DAGA_SECUNDARIA ? 'DAGA_SECUNDARIA' : ranura;
            return `
            <div class="ranura-equipo" data-ranura="${ranura}">
                ${heroe.equipo[equipada] ? articulo(heroe.equipo[equipada], ranura === 'ARMAS' || heroe.equipo[equipada].fijo
                    ? '' : boton('Desequipar', 'desequipar', equipada),
                    izquierda ? '<small>Mano izquierda</small>' : '', 1, { desplegable: true })
                    : `<article class="tarjeta"><h3>${izquierda ? 'Mano izquierda' : ranurasEquipo[ranura]}</h3><small>${ranura !== 'ESCUDO' ? 'Ranura vacía'
                        : heroe.equipo.ARMAS?.dosManos ? 'Ocupada por un arma de dos manos' : 'Ranura vacía'}</small></article>`}
            </div>`;
        }).join('')}</div>`;
    } else if (panel === 'tienda') {
        const vendiendo = categoria === 'VENDER';
        const articulos = vendiendo
            ? agruparConsumibles(partida.inventario).map(({ objeto, cantidad }) =>
                articulo(objeto, objeto.noVendible ? '' : boton(`Vender por ${objeto.precioVenta} MO`, 'vender', objeto.id), '', cantidad)).join('')
            : partida.tienda.filter(({objeto}) => objeto.categoria === categoria && mostrarObjeto(objeto)).map(({objeto, precio, existencias, victoriasParaReponer}) => {
                const disponible = existencias !== 0 && (partida.oroIlimitado || partida.oro >= precio);
                const etiqueta = objeto.id ? 'Recomprar' : 'Comprar';
                return articulo(objeto, boton(`${etiqueta} por ${precio} MO`, objeto.id ? 'recomprar' : 'comprar',
                    objeto.id ?? objeto.codigo, disponible ? '' : 'disabled'),
                    `<small>${objeto.id ? 'Segunda mano · ' : ''}${victoriasParaReponer
                        ? `Se repone en ${victoriasParaReponer} ${victoriasParaReponer === 1 ? 'victoria' : 'victorias'}`
                        : existencias === 0 ? 'Agotado' : existencias == null ? 'Existencias ilimitadas' : '1 unidad'}</small>` + comparacion(objeto, heroe));
            }).join('');
        const sinArticulos = vendiendo ? 'No tienes objetos para vender.' : 'No hay artículos de esta categoría para este héroe.';
        contenido = `<h2>${partida.ronda > 15 ? 'Tienda dracónica' : 'Tienda'}</h2>${vendiendo ? '' : selector}${pestanasCategorias(categoria, true)}
            <div class="rejilla-objetos">${articulos || `<p class="ayuda">${sinArticulos}</p>`}</div>`;
    } else {
        contenido = `<h2>Subida de nivel</h2>${selector}
            <p>Nivel ${heroe.nivel} · ${heroe.experiencia}/${heroe.experienciaSiguiente} EXP · ${heroe.puntos} puntos disponibles</p>
            <div class="fila">${Object.entries({PV: heroe.base.pvMaximos, PM: heroe.base.pmMaximos, FUE: heroe.base.fuerza,
                DEF: heroe.base.defensa, INT: heroe.base.inteligencia, RES: heroe.base.resistencia, VEL: heroe.base.velocidad,
                DES: heroe.base.destreza}).filter(([, valor]) => valor !== undefined)
                .map(([atributo, valor]) => boton(`${atributo === 'PM' ? 'PC' : atributo} ${valor} · +1 punto`, 'atributo', atributo,
                    heroe.puntos ? '' : 'disabled')).join('')}</div>`;
    }
    if (permiteTodos) {
        const titulo = `<h2>${paneles[panel]}</h2>`;
        contenido = vistaDeGrupo ? titulo + selector + contenido : `${titulo}
            <div class="campamento-con-ficha">
                <div class="columna-heroe">${selector}${luchador(heroe, { enCampamento: true, mostrarEquipo: false })}</div>
                <div class="contenido-heroe">${contenido}</div>
            </div>
            <h3 class="fila">Objetos del inventario</h3>
            ${listadoEquipo()}`;
    }
    juego.innerHTML = `<div class="pestanas pestanas-campamento">${Object.entries(paneles)
        .filter(([clave]) => (clave !== 'tienda' || partida.tienda.length) && (clave !== 'recompensas' || !inicial))
        .map(([clave, etiqueta]) => {
            const puntos = clave === 'nivel' && puntosPendientes;
            const ayuda = puntos ? escapar(`${etiqueta} · ${etiquetaPuntos(puntos)}`) : '';
            return boton(puntos ? `${etiqueta} (${puntos})` : etiqueta, 'panel', clave,
                `aria-pressed="${panel === clave}"${ayuda ? ` title="${ayuda}" aria-label="${ayuda}"` : ''}`);
        }).join('')}
        ${inicial ? boton('Iniciar combate', 'avanzar', '', 'class="principal iniciar-combate"') : ''}</div>
        <section>${contenido}</section>
        ${inicial ? '' : `<div class="fila">${boton('Siguiente combate', 'avanzar', '', 'class="principal"')}</div>${historial()}`}`;
    for (const ficha of juego.querySelectorAll('.ficha-grupo.caido')) {
        const caido = partida.heroes.find(heroe => heroe.id === ficha.dataset.combatiente);
        void mostrarSpriteCombatiente(caido, ficha.querySelector('.figura-combate'));
    }
}

function etiquetaPuntos(puntos) {
    return puntos === 1 ? '1 punto pendiente' : `${puntos} puntos pendientes`;
}

document.addEventListener('click', async evento => {
    const boton = evento.target.closest('button[data-accion]');
    if (!boton || ocupado) return;
    const {accion, valor} = boton.dataset;
    switch (accion) {
        case 'elegir-accion':
            accionElegida = accionElegida === valor ? null : valor;
            actualizarMenuAcciones(accion, valor);
            break;
        case 'objetos-combate':
            objetosAbiertos = !objetosAbiertos;
            accionElegida = null;
            actualizarMenuAcciones(accion, valor);
            break;
        case 'ejecutar-accion': {
            const { habilidad, objeto } = boton.dataset;
            accionElegida = null;
            objetosAbiertos = false;
            await operar(objeto ? 'consumir' : 'accion', {
                turno: partida.turno, actor: partida.orden[0], habilidad,
                objetivo: valor || null, objeto: objeto || null
            }, boton.closest('.objetivos-accion') ? boton : undefined);
            break;
        }
        case 'elegir-dificultad':
            eligiendoDificultad = !eligiendoDificultad;
            mostrar();
            juego.querySelector(eligiendoDificultad ? '#dificultad' : 'button[data-accion="elegir-dificultad"]')?.focus();
            break;
        case 'crear':
            seleccion = [];
            rondaInicial = 1;
            if (await operar('crear')) {
                eligiendoDificultad = false;
                localStorage.setItem(`${clave}-dificultad`, dificultadElegida);
                localStorage.setItem(`${clave}-ronda-inicial`, String(rondaInicial));
                juego.querySelector('button[data-accion="clase"]')?.focus();
            }
            break;
        case 'devorador-de-reyes': await operar('devorador-de-reyes'); break;
        case 'portada':
            if (partida.estado === 'SELECCION_PERSONAJES' || partida.estado === 'DERROTA'
                || window.confirm('¿Volver a la portada y abandonar este asedio?')) {
                paginaMiscelanea = null;
                volverAlInicio();
                juego.querySelector('button[data-accion="elegir-dificultad"]')?.focus();
            }
            break;
        case 'reiniciar':
            paginaMiscelanea = null;
            if (partida.ronda && !(partida.devoradorDeReyes && partida.estado === 'DERROTA')
                && !window.confirm('¿Empezar una nueva partida? Se perderá el progreso actual.')) break;
            if (await operar('reiniciar')) {
                seleccion = [];
                rondaInicial = 1;
                localStorage.setItem(`${clave}-ronda-inicial`, String(rondaInicial));
                mostrar();
            }
            break;
        case 'conceptos':
            paginaMiscelanea = 'conceptos';
            mostrar();
            juego.querySelector('button[data-accion="cerrar-miscelanea"]').focus();
            break;
        case 'bestiario':
            ocupado = true;
            try {
                fichasBestiario ??= await api(`${ruta}/bestiario`);
                paginaMiscelanea = 'bestiario';
                mostrar();
                juego.querySelector('button[data-accion="cerrar-miscelanea"]').focus();
            } catch (error) {
                informar(error.message);
            } finally {
                ocupado = false;
            }
            break;
        case 'cerrar-miscelanea': {
            const paginaAnterior = paginaMiscelanea;
            paginaMiscelanea = null;
            mostrar();
            juego.querySelector(`button[data-accion="${paginaAnterior}"]`)?.focus();
            break;
        }
        case 'clase':
            if (seleccion.includes(valor)) seleccion = seleccion.filter(clase => clase !== valor);
            else if (seleccion.length < 3) seleccion = [...seleccion, valor];
            else { informar('Quita una clase para elegir otra.'); break; }
            mostrar();
            juego.querySelector(`[data-valor="${valor}"]`)?.focus();
            break;
        case 'iniciar':
            if (await operar('seleccion', { clases: seleccion, dificultad: dificultadElegida })) {
                await operar('preparar', { dificultad: dificultadElegida, ronda: dificultadElegida === 'PRUEBAS' ? rondaInicial : 1 });
            }
            break;
        case 'panel':
            panel = valor;
            pocionAbierta = null;
            if (panel === 'inventario' || panel === 'equipo') {
                todosLosHeroes = true;
                categoriasInventario[panel] = 'TODOS';
            }
            if (panel === 'nivel' && !partida.heroes.find(heroe => heroe.id === heroeElegido)?.puntos) {
                heroeElegido = partida.heroes.find(heroe => heroe.puntos > 0)?.id ?? heroeElegido;
            }
            mostrar();
            break;
        case 'categoria':
            pocionAbierta = null;
            if (panel === 'inventario' || panel === 'equipo') categoriasInventario[panel] = valor;
            else categoria = valor;
            mostrar();
            juego.querySelector('button[data-accion="categoria"][aria-pressed="true"]')?.focus();
            break;
        case 'recoger': await operar('recoger', { objeto: valor }); break;
        case 'equipar': await operar('equipar', { actor: heroeElegido, objeto: valor, ranura: boton.dataset.ranura }); break;
        case 'desequipar': await operar('desequipar', { actor: heroeElegido, ranura: valor }); break;
        case 'comprar': await operarTransaccion(boton, 'comprar', { codigo: valor }); break;
        case 'recomprar': await operarTransaccion(boton, 'comprar', { objeto: valor }); break;
        case 'vender': await operarTransaccion(boton, 'vender', { objeto: valor }); break;
        case 'elegir-pocion':
            pocionAbierta = pocionAbierta === valor ? null : valor;
            mostrarCampamento();
            juego.querySelector(`button[data-accion="elegir-pocion"][data-valor="${valor}"]`)?.focus();
            break;
        case 'pocion': {
            const objetivo = partida.heroes.find(heroe => heroe.id === valor);
            const usuario = objetivo.pv > 0 ? objetivo : partida.heroes.find(heroe => heroe.pv > 0);
            pocionAbierta = null;
            await operar('consumir', { actor: usuario.id, objetivo: objetivo.id, objeto: boton.dataset.objeto }, boton);
            break;
        }
        case 'atributo':
            boton.classList.add('accion-confirmada');
            await operar('atributos', { actor: heroeElegido, atributo: valor, cantidad: 1 });
            break;
        case 'avanzar':
            if (partida.botin.length && !window.confirm('¿Avanzar sin recoger el botín restante?')) break;
            await operar('avanzar', { ronda: partida.ronda });
            break;
    }
});

juego.addEventListener('change', evento => {
    if (ocupado) return;
    if (evento.target.id === 'dificultad') {
        dificultadElegida = evento.target.value;
    } else if (evento.target.id === 'ronda-inicial') {
        rondaInicial = Number(evento.target.value);
        localStorage.setItem(`${clave}-ronda-inicial`, String(rondaInicial));
    } else if (evento.target.id === 'heroe') {
        if (panel === 'equipo') todosLosHeroes = evento.target.value === 'TODOS';
        if (evento.target.value !== 'TODOS') heroeElegido = evento.target.value;
        mostrarCampamento();
        juego.querySelector('#heroe').focus();
    }
});

document.addEventListener('keydown', async evento => {
    if (ocupado || paginaMiscelanea || partida?.estado !== 'SELECCION_PERSONAJES'
        || partida.gabrielDesbloqueado || dificultadElegida === 'PRUEBAS') return;
    if (evento.repeat || evento.ctrlKey || evento.altKey || evento.metaKey) return;
    if (partidaKonami !== partida.id) {
        partidaKonami = partida.id;
        teclasKonami = [];
    }

    const tecla = evento.key.length === 1 ? evento.key.toLowerCase() : evento.key;
    teclasKonami.push(tecla);
    if (teclasKonami.length > codigoKonami.length) teclasKonami.shift();
    if (teclasKonami.length !== codigoKonami.length || !codigoKonami.every((paso, i) => paso === teclasKonami[i])) return;

    evento.preventDefault();
    const teclas = teclasKonami;
    teclasKonami = [];
    if (await operar('desbloquear-gabriel', { teclas })) {
        informar('Gabriel, el Forastero, se ha unido a la selección.');
        juego.querySelector('button[data-accion="clase"][data-valor="FORASTERO"]')?.focus();
    }
});

juego.addEventListener('keydown', evento => {
    if (ocupado || evento.key !== 'Escape') return;
    if (pocionAbierta && evento.target.closest('.articulo')?.querySelector('.objetivos-pocion')) {
        evento.preventDefault();
        const objeto = pocionAbierta;
        pocionAbierta = null;
        mostrarCampamento();
        juego.querySelector(`button[data-accion="elegir-pocion"][data-valor="${objeto}"]`)?.focus();
        return;
    }
    if (!evento.target.closest('.menu-acciones')) return;
    if (!accionElegida && !objetosAbiertos) return;
    evento.preventDefault();
    const anterior = accionElegida;
    accionElegida = null;
    if (anterior) {
        actualizarMenuAcciones('elegir-accion', anterior);
    } else {
        objetosAbiertos = false;
        actualizarMenuAcciones('objetos-combate', '');
    }
});

async function iniciar() {
    mostrar();
    try {
        perfiles = await api(`${ruta}/clases`);
        const guardada = localStorage.getItem(clave);
        if (guardada) {
            actualizar(await api(`${ruta}/${guardada}`));
            seleccion = partida.heroes.map(heroe => heroe.tipo);
            const preferida = localStorage.getItem(`${clave}-dificultad`);
            if (Object.hasOwn(dificultades, preferida)) dificultadElegida = preferida;
            const rondaGuardada = Number(localStorage.getItem(`${clave}-ronda-inicial`));
            if (partida.combatesDePruebas?.some(({ ronda }) => ronda === rondaGuardada)) rondaInicial = rondaGuardada;
        }
        mostrar();
    } catch (error) {
        if (error.estado === 404) volverAlInicio();
        else informar(error.message);
    }
}

iniciar();
