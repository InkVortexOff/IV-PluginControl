# IV-PluginControl

[![Paper](https://img.shields.io/badge/Paper-1.16-2f6fb3?style=flat-square)](https://papermc.io/)
![Minecraft](https://img.shields.io/badge/Minecraft-1.16-3fa34d?style=flat-square)
![Java](https://img.shields.io/badge/Java-1.8-orange?style=flat-square)
![Version](https://img.shields.io/badge/version-1.1.0-blue?style=flat-square)

NetRunnerOS-inspired plugin monitoring, diagnostics and control

[Скачать последний релиз](https://github.com/InkVortexOff/IV-PluginControl/releases/latest) · [Все релизы](https://github.com/InkVortexOff/IV-PluginControl/releases) · [Сообщить о проблеме](https://github.com/InkVortexOff/IV-PluginControl/issues)

## Возможности

- **NetRunnerOS-inspired plugin monitoring, diagnostics and control**
- Команда `/ivpc` — IV-PluginControl management interface
- Гибкая конфигурация (`config.yml`): разделы `settings`, `monitor`, `security`, `storage`, `web`.

## Команды

| Команда | Описание |
| --- | --- |
| `/ivpc` | IV-PluginControl management interface · `/ivpc` |

## Права

| Право | Назначение |
| --- | --- |
| `ivpc.admin` |  |
| `ivpc.inspect` |  |
| `ivpc.monitor` |  |
| `ivpc.control` |  |
| `ivpc.diagnostics` |  |

## Установка

1. Скачайте `IV-PluginControl-1.1.0.jar` со страницы релизов.
2. Положите jar в папку `plugins/` сервера Paper.
3. Запустите сервер — конфигурация появится в `plugins/IV-PluginControl/config.yml`.

## Сборка из исходников

```bash
mvn clean package
```

## Автор

Разработано студией **InkVortexOff**.

## Лицензия

MIT — см. файл [LICENSE](LICENSE).
