# JFrog local gratis para Maven y Docker

Este repositorio levanta dos instancias locales de JFrog con Docker Compose:

- `maven-artifactory`: JFrog Artifactory OSS para repositorios Maven.
- `jcr`: JFrog Container Registry para repositorios Docker.

Son dos instancias separadas. No comparten usuarios, passwords, repositorios, base de datos ni configuracion.

## Que incluye este repo

```text
compose.yaml          Servicios Docker Compose
.env                  Versiones, puertos y credenciales locales de PostgreSQL
system-maven.yaml     Configuracion de Artifactory OSS para Maven
system-jcr.yaml       Configuracion de JFrog Container Registry
demo-maven/           Proyecto Maven de prueba
demo-docker/          Imagen Docker de prueba
```

Los directorios generados no se versionan:

```text
.tools/
demo-maven/target/
demo-docker/*.tar
```

## Requisitos

Necesitas tener instalado:

```bash
docker --version
docker compose version
```

Para el demo Maven necesitas Java 17 o superior:

```bash
java -version
```

Si tienes Maven instalado globalmente, puedes usar `mvn`. Si no, instala Maven localmente en `.tools/maven` con los pasos de la seccion "Instalar Maven local".

## Puertos usados

| Servicio | Uso | URL |
| --- | --- | --- |
| Artifactory OSS Maven UI | Pantalla web Maven | `http://localhost:8082/ui/` |
| Artifactory OSS Maven API | Deploy Maven | `http://localhost:8081/artifactory` |
| JFrog Container Registry UI | Pantalla web Docker | `http://localhost:8084/ui/` |
| JFrog Container Registry API | Docker registry HTTP | `http://localhost:8084/v2/` |

Los valores vienen de `.env`:

```dotenv
ARTIFACTORY_VERSION=7.146.7

MAVEN_ARTIFACTORY_IMAGE=releases-docker.jfrog.io/jfrog/artifactory-oss
MAVEN_API_PORT=8081
MAVEN_UI_PORT=8082

JCR_IMAGE=releases-docker.jfrog.io/jfrog/artifactory-jcr
JCR_API_PORT=8083
JCR_UI_PORT=8084

POSTGRES_VERSION=16
POSTGRES_DB=artifactory
POSTGRES_USER=artifactory
POSTGRES_PASSWORD=artifactory
```

## Levantar todo desde cero

Desde la raiz del repo:

```bash
docker compose up -d
```

Ver estado:

```bash
docker compose ps
```

Esperar readiness de Maven:

```bash
curl http://localhost:8082/router/api/v1/system/readiness
```

Esperar readiness de JCR:

```bash
curl http://localhost:8084/router/api/v1/system/readiness
```

La respuesta correcta es:

```json
{"code":"OK"}
```

Ver logs si algo tarda:

```bash
docker compose logs -f maven-artifactory
docker compose logs -f jcr
```

El primer arranque puede tardar varios minutos.

## Login web

Maven UI:

```text
http://localhost:8082/ui/
```

Docker/JCR UI:

```text
http://localhost:8084/ui/
```

Credenciales iniciales en una instalacion nueva:

```text
usuario: admin
password: password
```

Despues del primer login, JFrog puede pedir cambiar el password. Si cambias el password, usa ese nuevo valor en los comandos de Maven y Docker.

## Crear repositorios desde la UI

En estas ediciones gratis, crear repositorios por REST API puede responder que la API es solo para Artifactory Pro. Crea los repositorios desde la UI.

### Repositorio Maven

En `http://localhost:8082/ui/` crea un repositorio local Maven con:

```text
Repository Key: demo
Package Type: Maven
Repository Type: Local
```

El demo Maven usa esta URL:

```text
http://localhost:8081/artifactory/demo
```

### Repositorio Docker

En `http://localhost:8084/ui/` crea un repositorio local Docker con:

```text
Repository Key: demox
Package Type: Docker
Repository Type: Local
Docker API Version: V2
```

El demo Docker usa esta imagen:

```text
localhost:8084/demox/jfrog-docker-demo:latest
```

## Instalar Maven local

Si tu maquina no tiene `mvn`, puedes instalar Maven solo dentro de este repo.

```bash
MAVEN_VERSION=3.9.14
mkdir -p .tools
curl -fsSLo ".tools/apache-maven-${MAVEN_VERSION}-bin.tar.gz" \
  "https://archive.apache.org/dist/maven/maven-3/${MAVEN_VERSION}/binaries/apache-maven-${MAVEN_VERSION}-bin.tar.gz"
curl -fsSLo ".tools/apache-maven-${MAVEN_VERSION}-bin.tar.gz.sha512" \
  "https://archive.apache.org/dist/maven/maven-3/${MAVEN_VERSION}/binaries/apache-maven-${MAVEN_VERSION}-bin.tar.gz.sha512"
test "$(tr -d '[:space:]' < ".tools/apache-maven-${MAVEN_VERSION}-bin.tar.gz.sha512")" = \
  "$(sha512sum ".tools/apache-maven-${MAVEN_VERSION}-bin.tar.gz" | awk '{print $1}')"
tar -xzf ".tools/apache-maven-${MAVEN_VERSION}-bin.tar.gz" -C .tools
ln -sfn "apache-maven-${MAVEN_VERSION}" .tools/maven
.tools/maven/bin/mvn -version
```

## Probar deploy Maven

El proyecto de prueba esta en:

```text
demo-maven/
```

Su `distributionManagement` apunta a:

```xml
<distributionManagement>
    <repository>
        <id>central</id>
        <name>localhost-demo-releases</name>
        <url>http://localhost:8081/artifactory/demo</url>
    </repository>
    <snapshotRepository>
        <id>snapshots</id>
        <name>localhost-demo-snapshots</name>
        <url>http://localhost:8081/artifactory/demo</url>
    </snapshotRepository>
</distributionManagement>
```

Exporta credenciales. Cambia el password si ya lo modificaste en la UI:

```bash
export ARTIFACTORY_USER=admin
export ARTIFACTORY_PASSWORD=password
```

Deploy usando Maven local:

```bash
cd demo-maven
../.tools/maven/bin/mvn -s settings.xml clean deploy -DskipTests
```

Deploy usando Maven global:

```bash
cd demo-maven
mvn -s settings.xml clean deploy -DskipTests
```

Artifact esperado:

```text
demo/com/localhost/demo/jfrog-maven-demo/1.0.0-SNAPSHOT/
```

Validar que Artifactory lo tiene:

```bash
curl -u "$ARTIFACTORY_USER:$ARTIFACTORY_PASSWORD" \
  http://localhost:8081/artifactory/api/storage/demo/com/localhost/demo/jfrog-maven-demo/1.0.0-SNAPSHOT
```

## Probar Docker login, build y push

Exporta credenciales para JCR. Cambia el password si ya lo modificaste en la UI:

```bash
export JCR_USER=admin
export JCR_PASSWORD=password
```

Login:

```bash
printf '%s\n' "$JCR_PASSWORD" | docker login localhost:8084 --username "$JCR_USER" --password-stdin
```

Build:

```bash
cd demo-docker
docker build -t localhost:8084/demox/jfrog-docker-demo:latest .
```

Probar imagen local:

```bash
docker run --rm localhost:8084/demox/jfrog-docker-demo:latest
```

Salida esperada:

```text
Hello from a demo Docker image pushed to local JFrog Container Registry.
```

### Configurar Docker para push por HTTP

Esta instalacion local de JCR esta expuesta por HTTP, no HTTPS. Para que `docker push` funcione, Docker Engine debe tratar `localhost:8084` como registry inseguro.

En Linux, edita `/etc/docker/daemon.json`:

```json
{
  "insecure-registries": ["localhost:8084", "127.0.0.1:8084"]
}
```

Reinicia Docker:

```bash
sudo systemctl restart docker
```

Vuelve a levantar los contenedores si se apagaron:

```bash
docker compose up -d
```

Push:

```bash
docker push localhost:8084/demox/jfrog-docker-demo:latest
```

Si no configuras `insecure-registries`, el error tipico es:

```text
remote error: tls: unrecognized name
```

Validar que JCR recibio la imagen:

```bash
curl -u "$JCR_USER:$JCR_PASSWORD" \
  http://localhost:8084/artifactory/api/storage/demox/jfrog-docker-demo/latest
```

Debe listar `manifest.json` y archivos `sha256__...`.

## Push Docker sin tocar daemon.json

Si no puedes editar `/etc/docker/daemon.json`, puedes empujar con `crane --insecure`.

Guardar la imagen:

```bash
cd ..
docker save localhost:8084/demox/jfrog-docker-demo:latest -o demo-docker/jfrog-docker-demo.tar
```

Login de `crane` usando un contenedor:

```bash
mkdir -p .tools/crane-docker-config
printf '%s\n' "$JCR_PASSWORD" | docker run --rm --network host -i \
  -v "$PWD/.tools/crane-docker-config:/config" \
  -e DOCKER_CONFIG=/config \
  gcr.io/go-containerregistry/crane:debug \
  auth login --insecure localhost:8084 -u "$JCR_USER" --password-stdin
```

Push con `crane`:

```bash
docker run --rm --network host \
  -v "$PWD/demo-docker:/work" \
  -v "$PWD/.tools/crane-docker-config:/config" \
  -e DOCKER_CONFIG=/config \
  gcr.io/go-containerregistry/crane:debug \
  push --insecure /work/jfrog-docker-demo.tar localhost:8084/demox/jfrog-docker-demo:latest
```

Ver digest:

```bash
docker run --rm --network host \
  -v "$PWD/.tools/crane-docker-config:/config" \
  -e DOCKER_CONFIG=/config \
  gcr.io/go-containerregistry/crane:debug \
  digest --insecure localhost:8084/demox/jfrog-docker-demo:latest
```

## Resetear password admin de JCR

Esto solo toca JCR, no Maven.

Crear archivo de bootstrap dentro del contenedor:

```bash
docker exec -u 0 jfrog-jcr sh -c \
  "printf '%s\n' 'admin@*=Password123' > /opt/jfrog/artifactory/var/etc/access/bootstrap.creds && \
   chown 1030:1030 /opt/jfrog/artifactory/var/etc/access/bootstrap.creds && \
   chmod 600 /opt/jfrog/artifactory/var/etc/access/bootstrap.creds"
```

Reiniciar solo JCR:

```bash
docker compose restart jcr
```

Esperar readiness:

```bash
curl http://localhost:8084/router/api/v1/system/readiness
```

Probar login:

```bash
curl -u admin:Password123 http://localhost:8084/artifactory/api/repositories
```

## Parar o borrar todo

Parar contenedores sin borrar datos:

```bash
docker compose down
```

Borrar estas dos instancias y empezar limpio:

```bash
docker compose down -v
```

Esto borra los volumenes nuevos:

```text
jfrogtest_maven_artifactory_data
jfrogtest_maven_postgres_data
jfrogtest_jcr_artifactory_data
jfrogtest_jcr_postgres_data
```

## Notas importantes

- Esta configuracion es para pruebas locales.
- No uses `POSTGRES_PASSWORD=artifactory` en ambientes compartidos.
- Maven y Docker viven en instancias JFrog distintas.
- Si quieres Maven y Docker en una sola instancia de Artifactory, normalmente necesitas Artifactory Pro o una licencia/trial.
- Los repositorios `demo` y `demox` viven dentro de los volumenes Docker. Si haces `docker compose down -v`, tienes que recrearlos desde la UI.
