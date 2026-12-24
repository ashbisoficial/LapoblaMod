# La Pobla

Mod del servidor **La Pobla** (roleplay tipo GTA en Minecraft) para **Forge 1.20.1**. Un solo jar con un paquete por sistema:

| Paquete | Estado | Qué hace |
|---|---|---|
| `economy` | primera versión | Banco: saldo digital, depositar, retirar, transferir |
| `jobs` | pendiente | Trabajos con sueldo conectados al banco |
| `police` | pendiente | Esposas, arresto, cárcel, nivel de búsqueda |
| `gm` | pendiente | Panel del game master: eventos, cronómetros, zonas, votación |
| `npc` | pendiente | NPCs con tienda y misiones |

> **Estado: el código aún no se ha probado en el juego.** Compila en GitHub Actions; si falla, el error sale en el paso "Compilar".

## Obtener el .jar

1. Pestaña **Actions** → workflow **Build La Pobla** (corre solo al subir cambios, o con *Run workflow*).
2. Descarga el artefacto **lapobla-jar**, o el `.jar` más reciente en **Releases → latest**.
3. Ponlo en la carpeta `mods` del servidor **y** de cada jugador, junto con **voranixmod** (obligatorio: de ahí salen las monedas). Forge 1.20.1 (47.x).

## Dinero

Las monedas son las de **voranixmod** (cada una vale 10 de la anterior):

| Moneda | Valor |
|---|---|
| `coin_estano` | $1 |
| `coin_silver` | $10 |
| `coin_gold` | $100 |
| `coin_mithril` | $1.000 |
| `coin_oricalco` | $10.000 |
| `coin_ajna` | $100.000 |

- **Efectivo** = las monedas del inventario (se pueden robar o perder).
- **Banco** = saldo digital, guardado con el mundo.

La Pobla **no se compila contra el código de voranixmod**: solo busca las monedas por su ID (`voranixmod:coin_estano`, ...). Si algún día cambian los IDs de las monedas, hay que actualizar `economy/Coin.java`.

## Comandos

| Comando | Qué hace |
|---|---|
| `/banco` o `/banco saldo` | Muestra saldo del banco y efectivo |
| `/banco depositar <monto>` / `depositar todo` | Pasa efectivo al banco (da vuelto si hace falta) |
| `/banco retirar <monto>` | Pasa saldo del banco a monedas |
| `/banco transferir <jugador> <monto>` | Envía dinero a otro jugador conectado |
| `/banco admin ver <jugador>` | Staff: ver banco y efectivo |
| `/banco admin dar\|quitar\|fijar <jugador> <monto>` | Staff: ajustar saldo |

Los comandos de `admin` piden permiso de operador (nivel 2).

## Próximos pasos de economía

- Cajero (bloque) con la misma lógica que los comandos.
- Sueldos automáticos desde `jobs`.
- Historial de movimientos y transferencias a jugadores desconectados.

## Cajero automático y billetera

- **Cajero** (`lapobla:atm`): bloque de 1×2 (tamaño real de un cajero, ~0,9 × 1,8 m). Clic derecho abre el menú: saldo, retirar $1 … $100.000, depositar y depositar todo. Al entregar efectivo se abre la bandeja, asoman los billetes, suena y la pantalla cambia a "retire su efectivo" (estado `dispensing`, 2 segundos). La pantalla tiene animación propia (`.mcmeta`) y alumbra.
- **Billetera** (`lapobla:billetera`): ítem de 9 espacios que solo acepta monedas de voranixmod. Clic derecho para abrirla. Sus monedas cuentan como efectivo: se pueden depositar y se cobra de ahí cuando faltan monedas sueltas. Si te la roban, se van las monedas.
- Texturas y modelos salen de `tools/gen_assets.py` (`python3 -I tools/gen_assets.py`); se pueden cambiar colores o medidas y regenerar.

## Billetes y fajos (pesos chilenos)

- Billetes de **1.000, 2.000, 5.000, 10.000 y 20.000 pesos** y **fajos de 10 billetes** de cada uno. Solo existen con La Pobla: los demás eventos siguen con las monedas de voranixmod.
- Son efectivo: el banco los cuenta, se pueden depositar, robar o esconder; caben en la billetera (los fajos no). Al pagar se usan primero las piezas más chicas y el vuelto se da en monedas.
- Se pueden colocar sobre cualquier superficie sólida (billete suelto o fajo) y se recogen rompiéndolos a mano.
- El cajero tiene un botón para retirar en **billetes** en vez de monedas (1.000 … 20.000 y un fajo de 20.000).
- Texturas y modelos: `python3 -I tools/gen_money.py --mod`.
- Pendiente: límite o desaparición de plata tirada por zona, y monedas sueltas colocables como bloque.

## Adicción

Sistema genérico: sirve con cualquier mod de drogas (por ejemplo Bad Habits). El staff marca qué items son sustancia:

- `/adiccion sustancia agregar <potencia 1-100>` con el item en la mano (o con el id al final). Quitar: `/adiccion sustancia quitar`. Lista: `/adiccion sustancia lista`.
- Cada vez que un jugador termina de usar ese item (comer, beber, fumar) sube su dependencia (0-100). Desde 20 es adicto.
- Sin dosis por medio día de juego entra en abstinencia (debilidad, lentitud, fatiga, náuseas si es grave). Otra dosis la alivia. Limpio, el nivel baja 5 por día de juego.
- 5 dosis seguidas en menos de un minuto: sobredosis (malestar, no mata).
- Jugador: `/adiccion estado`, `/adiccion tratamiento` (cuesta $50.000 pesos del banco y lo deja limpio).
- Staff: `/adiccion admin ver|poner|limpiar <jugador>`.
- Pendiente: conectar con la policía (consumo/porte) cuando exista ese módulo.

## Ciudad (señalética y ambientación chilena)

Pestaña creativa **La Pobla - Ciudad**, 83 bloques:
- **Calzada:** asfalto (liso, agrietado, gastado, con parche), línea amarilla doble y simple, línea blanca de borde y discontinua, paso de cebra, línea de detención, flecha, tapa de alcantarilla, sumidero, lomo de toro. Las marcas se giran según hacia dónde mires al ponerlas.
- **Vereda:** vereda, vereda rota, baldosa podotáctil (amarilla), solera, losa baja, vereda hundida, vereda sin baldosas (tierra y escombros).
- **Huecos (se puede caer o pasar por encima):** bache, bache irregular, bache con agua, socavón, socavón grande, alcantarilla abierta, y baches/socavones en vereda.
- **Señales de tránsito (con poste):** PARE, Ceda el Paso, velocidades 30/40/50/60/80/100, prohibido estacionar, prohibido el ingreso, prohibido virar en U, estacionamiento, paradero, hospital, calle sin salida, cruce peatonal, zona escolar, lomo de toro, curva, siga recto/derecha/izquierda, sentido del tránsito, placa de calle, ciclovía, letrero Carabineros.
- **Letreros de pared:** se arrienda, se vende, abierto, cerrado, farmacia, almacén, minimarket, botillería, panadería, carnicería, ferretería, peluquería, verdulería, cocinería, bomberos, no pasar; grafitis y afiches. Se pegan a cualquier pared (clic en la cara del muro).
- **Mobiliario:** cono, valla de obra, basurero, grifo, poste, luminaria (da luz), banca.

Todo sale de `tools/gen_city.py` (texturas, modelos, nombres y el catálogo que lee el mod). Para agregar un bloque se suma a ese script y se vuelve a correr.

## Teléfono (MRPhone 0.9.4 beta, opcional)

- La app Banco del teléfono usa el banco de La Pobla (mismo saldo que el cajero y `/banco`).
- Estilo pixelado: íconos, marcos, teléfonos y 5 carcasas espumosas (reemplazan las del mod; se ponen y sacan igual).
- Texturas propias, generadas con `python3 -I tools/gen_phone_pixel.py <código de MRPhone>`.

Con MRPhone instalado, el teléfono y sus 5 carcasas aparecen también en la pestaña **La Pobla**, y el staff puede darlos con `/telefono dar [jugador]` y `/telefono carcasas [jugador]`.
