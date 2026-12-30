# Skin Weapon (Fabric, Minecraft 26.2)

Нужны JDK 25 и Gradle 9.5.1.

    gradle wrapper --gradle-version 9.5.1
    ./gradlew build        # готовый jar в build/libs
    ./gradlew runClient    # тестовый запуск

Мод и Fabric API ставятся и на клиент, и на сервер. Меню открывается клавишей H.

Проверка после сборки: катана в руке от 1-го и 3-го лица; превью в меню;
второй игрок видит скин; скин сохраняется после перезахода в мир.
