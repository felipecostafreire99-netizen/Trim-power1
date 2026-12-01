# MoldePowers

Moldes de ferraria concedem efeitos de pocao enquanto estao na mao principal ou na offhand.

| Molde (Material ID)                         | Efeito           | Nivel |
|---------------------------------------------|------------------|-------|
| SENTRY_ARMOR_TRIM_SMITHING_TEMPLATE         | Forca            | II    |
| VEX_ARMOR_TRIM_SMITHING_TEMPLATE            | Velocidade       | III   |
| RIB_ARMOR_TRIM_SMITHING_TEMPLATE            | Res. ao Fogo     | II    |
| SILENCE_ARMOR_TRIM_SMITHING_TEMPLATE        | Resistencia      | I     |

## Compilar
Requisitos: JDK 25 e Gradle 9.1+ (ou gere o wrapper com `gradle wrapper`).

    gradle build          # ou ./gradlew build
    # JAR: build/libs/MoldePowers-1.0.0.jar

Copie o JAR para `plugins/` de um servidor Paper 26.3 (Java 25).
Comando: `/moldepowers reload` (permissao `moldepowers.admin`).
