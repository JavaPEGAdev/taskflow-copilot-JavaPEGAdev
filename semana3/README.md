# Proyecto final · Semana 3 · GitHub Copilot

> Plantilla del documento del proyecto final. Se copia a `semana3/README.md` de tu repo
> `taskflow-copilot-javapegadev` y se llena **con datos de tu repo**: cada sección dice de dónde
> sale cada valor. Borra las líneas que empiezan con `>` cuando termines.

**Alumno:** `JOSE PILLADO` · **Usuario de GitHub:** `javapegadev`

## 1. Qué construí

> Marca **una** fila con `x` y borra las otras dos.

| | Feature | Especificación |
|---|---|---|
| [x] | `GET /reports/progress` — avance por proyecto | [`specs/progress.md`](../specs/progress.md) |

## 2. El pull request

- **URL del PR (mergeado):** `https://github.com/javapegadev/taskflow-copilot-javapegadev/pull/5`
- **Commit del merge en `main`:** `Merge pull request #10 from JavaPEGAdev/feature/progress`
- **Comentarios de Copilot code review:** `cero referencia -> https://github.com/JavaPEGAdev/taskflow-copilot-JavaPEGAdev/pull/10`

## 3. Cómo lo hice

> Una fila por paso. La columna «Evidencia» apunta a un archivo de esta carpeta o a un comando que
> cualquiera puede repetir.

| Paso | Qué hice | Evidencia |
|---|---|---|
| Rama y spec | `git switch -c feature/progress` y copié la spec a `specs/` | `git log --oneline main..feature/progress` (antes del merge) |
| Implementación | `copilot -p "/crear-endpoint-taskflow …"` con `gpt-6-luna` | `semana3/sesion-implementacion.md` (tiene la línea `Skill "crear-endpoint-taskflow" loaded successfully`) |
| Revisión | agente `revisor` sobre `semana3/proyecto-final.diff` | `semana3/revision.md` (termina con `Veredicto:`) |
| Tests | `mvn test` en verde | `Tests run: 78, Failures: 0, Errors: 0, Skipped: 0` |
| Comprobación REST | `verificar.ps1` con `casos-progress.ps1` | sección 5 de este documento |
| Code review | Copilot en el PR | la pestaña *Files changed* del PR |

## 4. Qué hizo el agente y qué corregí yo

> Una fila por cada cosa que **no** quedó como la pedía la spec o la checklist: la encontró el
> revisor, Copilot code review, un test, `verificar.ps1` o tú leyendo el diff. Si el agente la
> corrigió con un prompt tuyo, dilo; si la corregiste a mano, también. Los hallazgos **falsos**
> (el revisor o Copilot pidieron algo que no hacía falta) también van: en «Qué hizo mal» escribe lo que
> pidieron y en «Cómo quedó» cómo comprobaste que era falso.

| # | Qué hizo mal el agente (archivo) | Quién lo detectó | Cómo quedó corregido |
|---|---|---|---|
| 1 | `El único hallazgo de la tabla (#1) ya está cubierto por `ProgresoProyectosIntegrationTest`: verifica el 401 sin token y que el progreso cambie tras el PATCH a `DONE`. No modifiqué tests que ya estaban en `main`. `mvn -q test` pasó.` | `se ejecuto la skill de revisor` |

**Lo que el agente hizo bien a la primera** (una o dos líneas): `corrió la suite de pruebas para verificar si algún test fallaba, depués checo si tenía que modificar algún archivo y al detectar que no era necesario los dejo sin modificaciones`

## 5. Comprobaciones REST

> Pega completa la salida de
> `pwsh -NoProfile -File .github/skills/verificar-taskflow/verificar.ps1` en la rama `main` después
> del merge (la última línea es `RESULTADO:`).

```text
Repositorio: C:\Users\52555\taskflow-copilot-JavaPEGAdev
URL de la app: http://127.0.0.1:8080
Empaquetando con Maven (mvn -q package -DskipTests), tarda unos segundos...
App arrancando (PID 8848). Esperando a que /info responda...
App lista en 14 s.
[OK]    GET /tasks/overdue devuelve solo la tarea 7
[OK]    GET /tasks/unassigned devuelve las tareas 4 y 6
[OK]    GET /projects/1/summary
[OK]    GET /projects/2/summary
[OK]    GET /projects/3/summary
[OK]    GET /projects/99/summary responde 404
[OK]    GET /projects/1/summary sin token responde 401
[OK]    GET /reports/progress devuelve los 3 proyectos con la semilla
[OK]    El proyecto 1 se llama «Plataforma TaskFlow»
[OK]    Tras pasar la tarea 1 a DONE, el proyecto 1 queda en 2/5 = 40
[OK]    GET /reports/progress sin token responde 401
App detenida (PID 8848).
[OK]    App apagada: el puerto 8080 ya no responde
RESULTADO: 12/12 OK
```

## 6. Créditos de la semana

> **De dónde sale cada número.** El total del mes: `https://github.com/settings/billing`, en el
> resumen por producto, el de Copilot (con **View details** ves el detalle). Los del proyecto final:
> la línea `AI Credits` que imprime cada `copilot -p` al terminar.

| Qué | AI credits |
|---|---|
| Usados en diciembre según github.com (incluye semanas anteriores si usaste Copilot antes) | `Plan       ■■■■■■■■■■■■■■■■■■■■ 3% used • resets in 21 days
           48 / 1,500 AIC` |
| Implementación con la skill (`AI Credits` del PF-2) | `AI Credits 1.51 (3m 10s)` |
| Revisión del `revisor` (`AI Credits` del PF-3) | `AI Credits 0.45 (1m 20s)` |
| Correcciones del PF-4 y del PF-6, si hubo (`AI Credits`) | `0` |
