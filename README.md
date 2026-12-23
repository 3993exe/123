# Stick Turbo — исправленная версия

1. Открой проект в GitHub Codespaces.
2. Запусти GitHub Actions workflow **Build Stick Turbo APK** или выполни `gradle assembleDebug`.
3. APK: `app/build/outputs/apk/debug/app-debug.apk`.

Что добавлено: режимы горизонталь/вертикаль/диагональ, отдельный FAST SPIN, маркеры с пересчётом координат при смене ориентации, STOP и остановка при отмене внедрённого жеста.

Важно: Android может отменять Accessibility-жест при пользовательском касании; сервис в таком случае останавливает цикл. Фактическое поведение зависит от прошивки и версии Android.
