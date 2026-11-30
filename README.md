# Visitas de Malezas · Ingenio Madre Tierra

Departamento de Malezas y Madurantes · Desarrollado por Armando Reyes

Aplicación de campo para programar y registrar las visitas de malezas después del corte (soca) o de la
siembra (plantía): tablero de lotes por visitar según su ventana de días, captura de la visita (control,
cobertura y malezas repartidas al 100 %, observaciones, propuesta, fotos y GPS), mapa de los lotes y
reporte en PDF para la zona. **Funciona sin señal**: lo capturado se guarda en el teléfono y sube solo.

## Dónde se usa

- **Web (PC o teléfono):** https://ajreyes-ingeniomt.github.io/visita-malezas/
  En el teléfono, menú del navegador → *Agregar a la pantalla de inicio* para tenerla como aplicación.
- **App de Android (APK):** [descargar la última versión](https://github.com/ajreyes-IngenioMT/visita-malezas/releases/latest/download/visitas-malezas.apk).
  Al instalar, Android pide permitir la instalación desde esa fuente. Las versiones nuevas se instalan encima.

Para entrar hace falta el usuario y la clave que da el administrador del módulo.

## Qué hay en este repositorio

| Archivo | Para qué |
|---|---|
| `index.html` | La aplicación completa (la misma que corre dentro de Apps Script) |
| `config.js` | La dirección del servidor (`API_URL_CONFIG`) |
| `sw.js`, `manifest.webmanifest`, `icono*` | Que abra sin señal y se pueda instalar |
| `android/` | Envoltura de Android (WebView con GPS y cámara) |
| `.github/workflows/apk.yml` | Compila el APK y lo publica en *Releases* |

El servidor (Google Apps Script) y el libro de datos **no** están aquí a propósito: viven en la cuenta
del departamento y el `.gitignore` impide subirlos.

## Mantenimiento

- **Cambió la aplicación:** reemplace `index.html` aquí y en Apps Script, y suba `VERSION` en `sw.js`
  para que los teléfonos tomen la versión nueva. El APK no hay que volver a compilarlo.
- **Nueva implementación del servidor:** si cambia la URL `/exec`, péguela en `config.js`.
- **APK:** cualquier cambio en `android/` publica una versión nueva; también se puede correr a mano en
  *Actions → App Android (APK) → Run workflow*. La firma va en *Settings → Secrets and variables →
  Actions*: `KEYSTORE_B64` (el archivo .jks en base64), `KEYSTORE_PASSWORD`, `KEY_ALIAS` y `KEY_PASSWORD`.
  Si la llave se pierde, las versiones nuevas ya no se instalan encima de las viejas: guarde una copia.
