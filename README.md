# Bank Batch - Actividad Exp1 S3 (PBY2203)

Proyecto para la actividad "Optimizando procesos batch para mejorar
la resiliencia de procesos". La idea es migrar 3 procesos batch del
Banco XYZ a Spring Batch: reporte de transacciones diarias, calculo
de intereses mensuales y generacion de estados de cuenta anuales.

## Que hice

Hice 4 Jobs en total (uno extra para poder probar los otros 3):

1. **accountLoadJob**: carga las cuentas desde `accounts.csv` a la
   base de datos. Hay que correrlo primero, porque los otros jobs
   necesitan que las cuentas ya existan.
2. **dailyTransactionReportJob**: lee `transactions.csv`, revisa que
   cada fila este bien, marca como anomalia los montos raros
   (negativos o muy grandes) y guarda todo en `transaction_summary`.
3. **monthlyInterestJob**: recorre las cuentas activas y les aplica
   interes segun si son de ahorro o prestamo, actualizando el saldo.
4. **annualStatementJob**: junta las transacciones del ano por cuenta
   y genera un estado de cuenta anual en `annual_statement`.

## Con que lo hice

- Java 17, Spring Boot 3.2.5, Spring Batch 5
- Spring Data JPA
- MySQL como base de datos (si quieren usar PostgreSQL u Oracle,
  solo hay que cambiar el driver y la url en `application.properties`)

## Como levantar la base de datos

Si no tienen MySQL instalado, dejé un `docker-compose.yml` que lo
deja listo con un solo comando:

```
docker compose up -d
```

Esto levanta MySQL en `localhost:3306` con la base `bank_batch_db`,
usuario `bankbatch` y clave `bankbatch`, que es lo mismo que ya esta
puesto en `application.properties`. No hay que cambiar nada mas.

Si a alguien le da error de puerto ocupado (porque ya tiene MySQL
corriendo en su pc), pueden cambiar el puerto en `docker-compose.yml`
(por ejemplo a `3307:3306`) y ajustar la url en
`application.properties` para que use ese mismo puerto.

Para bajar el contenedor: `docker compose down`.

## Como esta organizado el codigo

```
src/main/java/com/duoc/bankbatch/
  batch/accountload/       -> job que carga las cuentas
  batch/dailytransactions/ -> job de transacciones diarias (multi-thread)
  batch/interest/          -> job de intereses mensuales (multi-thread)
  batch/annualstatement/   -> job de estados de cuenta (particionado)
  common/                  -> un reader que arme para que sea seguro
                               usarlo con varios hilos a la vez
  entity/                  -> las entidades JPA
  repository/              -> repositorios de Spring Data
  model/                   -> clases para leer los CSV
  policy/                  -> la skip policy que arme para los errores
  listener/                -> listeners para loguear errores y avisos
  exception/               -> excepcion propia para filas con datos malos
src/main/resources/
  application.properties
  data/accounts.csv
  data/transactions.csv
```

## Como maneje los errores

- Hice una skip policy propia (`BankBatchSkipPolicy`) que salta las
  filas que fallan al leer el CSV o que tienen datos invalidos, hasta
  un limite que se puede configurar (`batch.skip-limit`). Si se pasa
  del limite, el job falla en vez de seguir saltando filas.
- Cada fila que se salta queda guardada en una tabla nueva
  (`batch_error_log`), con el job donde paso, el motivo del error y
  el dato crudo que fallo. Asi queda como evidencia de que el sistema
  esta manejando los errores y no simplemente ignorandolos.
- Tambien le puse reintentos (`retryLimit(3)`) por si hay algun
  problema pasajero de conexion con la base de datos.
- En el processor de transacciones valido que la cuenta exista, que
  la fecha tenga el formato correcto y que el monto sea un numero
  valido antes de guardar cualquier cosa.

## Como escale el procesamiento

La actividad pedia elegir entre multi-thread o particiones, asi que
use las dos para mostrar como funciona cada una:

- **Multi-thread**: lo use en `dailyTransactionReportJob` y en
  `monthlyInterestJob`. Cada uno tiene su propio pool de hilos
  (`ThreadPoolTaskExecutor`) y la cantidad de hilos se puede cambiar
  en `application.properties`. Tuve que usar un reader sincronizado
  para que no se pisaran los hilos al leer los datos.
- **Particionado**: lo use en `annualStatementJob`. Divide las
  cuentas en varias particiones (por defecto 4, configurable) y cada
  particion corre en paralelo en su propio hilo.

## Como correrlo

1. Levantar la base de datos con `docker compose up -d`.
2. Compilar el proyecto: `mvn clean package`
3. Correr cada job, uno por uno, en este orden:

```
java -jar target/bank-batch-1.0.0.jar --spring.batch.job.name=accountLoadJob
java -jar target/bank-batch-1.0.0.jar --spring.batch.job.name=dailyTransactionReportJob
java -jar target/bank-batch-1.0.0.jar --spring.batch.job.name=monthlyInterestJob
java -jar target/bank-batch-1.0.0.jar --spring.batch.job.name=annualStatementJob
```

Los CSV de prueba estan en `src/main/resources/data/` y tienen
algunas filas mal a proposito (monto no numerico, cuenta que no
existe, fecha mal escrita) para poder mostrar que el skip y el
registro en `batch_error_log` funcionan.

## Sobre el dataset de la actividad

La actividad pide basarse en
`https://github.com/KariVillagran/bank_legacy_data`. Use un esquema
de CSV parecido al que describe la actividad (transacciones diarias
y cuentas de ahorro/prestamo). Si el repo real tiene columnas
distintas, solo hay que ajustar los nombres de columnas en
`DailyTransactionJobConfig` y `AccountLoadJobConfig`, y cambiar los
archivos CSV de ejemplo.
