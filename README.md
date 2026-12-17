<!--

    Copyright (c) 2017-present Sonatype, Inc.

    Licensed under the Apache License, Version 2.0 (the "License");
    you may not use this file except in compliance with the License.
    You may obtain a copy of the License at

         http://www.apache.org/licenses/LICENSE-2.0

    Unless required by applicable law or agreed to in writing, software
    distributed under the License is distributed on an "AS IS" BASIS,
    WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
    See the License for the specific language governing permissions and
    limitations under the License.

-->
# Sonatype Nexus IQ Server Docker: sonatype/nexus-iq-server

A Dockerfile for Sonatype Nexus IQ Server, based on [Red Hat Universal Base Image](https://www.redhat.com/en/blog/introducing-red-hat-universal-base-image).

* [Migration](#migration)
* [Runtime Server Configuation](#runtime-server-configuration)
* [Persistent Data](#persistent-data)
* [Running](#running)
* [Product License Installation](#product-license-installation)
* [Building the Nexus IQ Server image](#building-the-nexus-iq-server-image)
  * [Customizing the Default Built config.yml](#customizing-the-default-built-configyml)
* [Extending the Nexus IQ Server Image](#extending-the-nexus-iq-server-image)
* [Testing the Dockerfile](#testing-the-dockerfile)
* [Hardened Image](#hardened-image)
* [Red Hat Certified Image](#red-hat-certified-image)
* [Project License](#project-license)

## Migration

### Upgrading from Version 177 or Earlier to Version 178 or Later
Version 1.178.0 of the Docker image changed the base image from [Red Hat UBI (Universal Base Image) Minimal](https://catalog.redhat.com/software/containers/ubi8-minimal/5c64772edd19c77a158ea216) to [OpenJDK 17 runtime image on UBI9](https://catalog.redhat.com/software/containers/ubi9/openjdk-17-runtime/61ee7d45384a3eb331996bee). As part of this, the image will run with Java 17 instead of Java 8.

### Upgrading from Version 124 or Earlier to Version 125 or Later
Version 1.125.0 of the Docker image changed the base image from [Red Hat UBI (Universal Base Image)](https://catalog.redhat.com/software/containers/ubi8/ubi/5c359854d70cc534b3a3784e) to [Red Hat UBI (Universal Base Image) Minimal](https://catalog.redhat.com/software/containers/ubi8-minimal/5c64772edd19c77a158ea216). As part of this, `dnf` is replaced by `microdnf` as the package manager.

### Upgrading from Release 118 to Release 119 or Later
The sonatype/nexus-iq-server docker image for IQ release 119 has fixed the issue with non-graceful shutdown of the IQ server. For stopping the IQ docker instance prior to release 119 (for the purpose of upgrading to 119 or any other reason) you would need to use the following command.

```
docker exec -ti $(docker container list -a | grep nexus-iq | head -n 1 | awk '{print$1}') bash -c 'kill -TERM "$(cat /sonatype-work/lock | cut -d"@" -f1)"'
```

Where the portion of the command surrounded by $(docker ...) returns the docker container_id of the IQ server. If you have already identified the container_id of the running IQ server, you can alternatively run the below command by replacing the container_id with the id of the container you have identified:

```
docker exec -ti container_id bash -c 'kill -TERM "$(cat /sonatype-work/lock | cut -d"@" -f1)"'
```


### Upgrading from Version 117 or Earlier to Version 118 or Later
Version 1.118.0 of the Docker image changed the UID of the nexus user from 997 to 1000, and changed it from a system account to a user account. This is to minimize the chance of a future collision with other UIDs. If you use this image with persistent data volumes, then for each volume you will need to run the following command:
```
docker run -it -u=0 -v [volume name]:[volume container path] sonatype/nexus-iq-server:1.118.0 chown -R nexus:nexus [volume container path]
```
e.g.
```
docker run -it -u=0 -v sonatype-work:/sonatype-work sonatype/nexus-iq-server:1.118.0 chown -R nexus:nexus /sonatype-work
```
This will start up a 1.118.0 IQ server container with root as the user, allowing it to chown the sonatype-work directory and its files to the correct nexus user.

### Upgrading from Version 100 or Earlier to Version 101 or Later
Version 1.101.0 of the Docker image changed the base image from [Red Hat UBI (Universal Base Image)](https://catalog.redhat.com/software/containers/ubi8/ubi/5c359854d70cc534b3a3784e) to a different [Red
Hat UBI that includes OpenJDK 1.8](https://catalog.redhat.com/software/containers/ubi8/openjdk-8/5dd6a48dbed8bd164a09589a). This was due to an effort to remove the dependency on Chef. As a result, the UID of
the `nexus` user has changed. If you use this image with persistent data volumes, then for each volume you will need to
run the following command:
```
docker run -it -u=0 -v [volume name]:[volume container path] sonatype/nexus-iq-server:1.101.0 chown -R nexus:nexus [volume container path]
```
e.g.
```
docker run -it -u=0 -v sonatype-work:/sonatype-work sonatype/nexus-iq-server:1.101.0 chown -R nexus:nexus /sonatype-work
```
This will start up a 1.101.0 IQ server container with `root` as the user, allowing it to chown the sonatype-work directory
and its files to the correct `nexus` user.

### Upgrading from Version 68 or Earlier to Version 69 or Later
Version 1.69.0 of the Docker image changed the base image from [CentOS](https://hub.docker.com/_/centos) to [Red Hat UBI (Universal Base Image)](https://catalog.redhat.com/software/containers/ubi8/ubi/5c359854d70cc534b3a3784e).
As a result, the UID of the `nexus` user has changed. If you use this image with persistent data volumes, then for each
volume you will need to run the following command:
```
docker run -it -u=0 -v [volume name]:[volume container path] sonatype/nexus-iq-server:1.69.0 chown -R nexus:nexus [volume container path]
```
e.g.
```
docker run -it -u=0 -v sonatype-work:/sonatype-work sonatype/nexus-iq-server:1.69.0 chown -R nexus:nexus /sonatype-work
```
This will start up a 1.69.0 IQ server container with `root` as the user, allowing it to chown the sonatype-work directory
and its files to the correct `nexus` user.

## Runtime Server Configuration

Installation of Nexus IQ Server application is to `/opt/sonatype/nexus-iq-server`.

By default, the IQ Server reads its [main configuration file](https://help.sonatype.com/iqserver/configuring/config.yml) from within the image at `/etc/nexus-iq-server/config.yml`.

There is an environment variable `JAVA_OPTS` that passes JVM arguments to the java command that launches IQ server.

This environment variable can be adjusted at runtime:

```
docker run -d -p 8070:8070 -p 8071:8071 --name nexus-iq-server -e JAVA_OPTS="-Doption=value" sonatype/nexus-iq-server
```

Further, you can [customize parts of the default config.yml settings by using Java system properties](https://help.sonatype.com/iqserver/configuring/advanced-server-configuration) defined inside the environment variable.

Example: To customize the logging level that IQ Server will use:

```
docker run -d -p 8070:8070 -p 8071:8071 --name nexus-iq-server -e JAVA_OPTS="-Ddw.logging.level=TRACE" sonatype/nexus-iq-server
```

### Runtime Server Configuration for Versions 101 and 102

Note that for version 101 and 102 `${JAVA_OPTS}` is missing from the startup script `start.sh` and so,
in addition to your command modifying the `JAVA_OPTS` environment variable (similar to the above), you must also run
```
docker exec nexus-iq-server sed -i 's/java/java \${JAVA_OPTS}/g' /opt/sonatype/nexus-iq-server/start.sh
docker restart nexus-iq-server
```

## Post-quantum key exchange

IQ Server runs the native `git` binary for source control work, and over HTTPS git uses the image's OpenSSL, not Java.
The UBI, slim and Red Hat images set the system crypto policy to `DEFAULT:SHA1:PQ`, so git and curl offer the hybrid
post-quantum group `X25519MLKEM768` first. Servers that don't support it negotiate a classical group as before. The
Alpine image's OpenSSL offers it by default.

The hybrid offer makes the TLS ClientHello larger, and some TLS-inspecting proxies and firewalls reject it. If git
connections fail through such a proxy, turn the post-quantum offer off without rebuilding the image. Copy the image's
OpenSSL policy, drop the ML-KEM groups (everything up to the first `/` on the `Groups` line), and mount the result
back read-only:

    docker run --rm --entrypoint cat sonatype/nexus-iq-server \
      /etc/crypto-policies/back-ends/opensslcnf.config \
      | sed -E 's#^Groups = [^/]*/#Groups = #' > opensslcnf.config

    docker run -d -p 8070:8070 -p 8071:8071 --name nexus-iq-server \
      -v $(pwd)/opensslcnf.config:/etc/crypto-policies/back-ends/opensslcnf.config:ro \
      sonatype/nexus-iq-server

To build an image without it, change `DEFAULT:SHA1:PQ` back to `DEFAULT:SHA1` in the Dockerfile. IQ Server's own
outbound HTTPS runs on Java instead; to turn post-quantum off there, add
`-Djdk.tls.namedGroups=x25519,secp256r1,secp384r1` to `JAVA_OPTS`.

## Persistent Data

There are two general approaches to handling persistent storage requirements
with Docker. See [Managing Data in Containers](https://docs.docker.com/engine/tutorials/dockervolumes/)
for additional information.

  1. *Use a data volume*.  Since data volumes are persistent
  until no containers use them, a volume can be created specifically for
  this purpose.  This is the recommended approach.

  ```
  docker volume create --name sonatype-work
  docker volume create --name sonatype-logs
  docker run -d -p 8070:8070 -p 8071:8071 --name nexus-iq-server -v sonatype-work:/sonatype-work -v sonatype-logs:/var/log/nexus-iq-server sonatype/nexus-iq-server
  ```

  2. *Mount a host directory as the volume*.  This is not portable, as it
  relies on the directory existing with correct permissions on the host.
  However it can be useful in certain situations where this volume needs
  to be assigned to certain specific underlying storage.

  ```
  mkdir /some/dir/sonatype-work
  mkdir /some/dir/sonatype-logs
  docker run -d -p 8070:8070 -p 8071:8071 --name nexus-iq-server -v /some/dir/sonatype-work:/sonatype-work -v /some/dir/sonatype-logs:/var/log/nexus-iq-server sonatype/nexus-iq-server
  ```

## Running

To run with ports 8070 (web UI) and 8071 (admin port) use:

    docker run -d -p 8070:8070 -p 8071:8071 --name nexus-iq-server sonatype/nexus-iq-server

or to let docker assign available ports use:

    docker run -d -p 8070 -p 8071 --name nexus-iq-server sonatype/nexus-iq-server

To get the assigned port or check if the server is running use:

    docker ps --filter "name=nexus-iq-server"

## Product License Installation

Once running, the IQ Server product license must be installed. This should be done [using the user interface](https://help.sonatype.com/iqserver/installing/iq-server-installation#IQServerInstallation-InstalltheLicense).

Default admin credentials are: `admin` / `admin123`

### Version 96 or Later
The IQ Server product license is stored in the database and so will survive image restarts as long as the database is
persisted.

### Version 95 or Earlier
The IQ Server product license is stored using Java preferences API. By default, the directory location is already
customized by a Java system property to be under the sonatype-work directory i.e.
`-Djava.util.prefs.userRoot=${SONATYPE_WORK}/javaprefs` so as to survive image restarts.

If customized using `JAVA_OPTS`, the absolute path to user prefs must point to an already created directory readable by the user account owning the process.

Under the preferences directory, IQ Server will store the installed license file at a path ./com/sonatype/clm/prefs.xml

## Building the Nexus IQ Server image

To build a docker image from the Dockerfile you can use this command:

    docker build --rm=true --tag=sonatype/nexus-iq-server .

The following optional variables can be used when building the image:

- IQ_SERVER_VERSION: Version of Nexus IQ Server
- IQ_SERVER_DOWNLOAD_URL: Base URL the IQ Server archive is downloaded from, without a trailing slash (default `https://download.sonatype.com/clm/server`). An archive from another location needs the matching checksum.
- IQ_SERVER_SHA256_X86_64 and IQ_SERVER_SHA256_AARCH: Hashes the downloaded IQ Server archive must match, or the build fails (`Dockerfile` and `Dockerfile.slim`). Required if `IQ_SERVER_VERSION` is provided.
- IQ_SERVER_SHA256: The same check for `Dockerfile.rh` and `Dockerfile.alpine`, which fetch a single x86_64 archive.
- IQ_RELEASE: The IQ Server release (`X.Y.Z`, without the build number) in the image's `release` label. Defaults to the latest release in `Dockerfile`, `Dockerfile.slim` and `Dockerfile.alpine`; required for `Dockerfile.rh`.
- SONATYPE_WORK: Path to Nexus IQ Server working directory where variable data is stored
- LOGS_HOME: Path to Nexus IQ Server directory where logs are stored
- GID: GID of the user group used when running the image
- UID: UID of the user used when running the image

### Customizing the Default config.yml

The `config.yml` file can be used to customize the Nexus IQ Server configuration.
See [IQ Server Configuration](https://help.sonatype.com/iqserver/configuring) for more details as to what values
are supported.

## Extending the Nexus IQ Server Image

If you would like to use this image as the basis for another image that adds additional packages,
take note that different versions of the image provide different package managers:

* Version 125 and newer provide `microdnf` as package manager.
* Version 101 and newer provide `dnf` as package manager.
* Version 100 and older provide `yum` as package manager.

## Testing the Dockerfile

Images are validated with [goss](https://github.com/goss-org/goss), run inside a `docker build` against the
already-built image by `Dockerfile.test`. This is the same check the CI pipeline runs. You need Docker with buildx.

Build a variant, then validate it:

    docker build -f Dockerfile -t nexus-iq-server:dev .

    docker build -f Dockerfile.test \
        --build-arg BASE_IMAGE=nexus-iq-server:dev \
        --build-arg GOSSFILE=goss.yaml \
        --target test-results --output type=local,dest=build/test-results .

Pick the suite that matches the Dockerfile you built:

| Dockerfile                          | `GOSSFILE`        |
| ----------------------------------- | ----------------- |
| `Dockerfile`, `Dockerfile.slim`     | `goss.yaml`       |
| `Dockerfile.rh`                     | `goss.rh.yaml`    |
| `Dockerfile.alpine`                 | `goss.alpine.yaml` |

`goss.common.yaml` is imported by all of them and is not run directly. `goss_wait.yaml` is the readiness gate that
waits for IQ Server to start. Allow roughly 20-30 seconds for readiness on a warm cache; a cold build also downloads
the IQ Server bundle.

**Pass or fail.** By default a failing check fails the `docker build` and the JUnit report is printed to the build log.
With `--build-arg CI=true` (what the pipeline uses) the build always exits 0 so the results are exported and the JUnit
report decides.

**Results.** `build/test-results` receives `goss-results.xml` (JUnit), `readiness.log` (readiness retries, plus the
healthcheck body on failure), `exit-code`, and `readiness-results.xml` if the readiness gate fails.

**Build args for `Dockerfile.test`:**

- `GOSSFILE`: suite to run (see above).
- `READY_TIMEOUT` / `READY_SLEEP`: readiness window and poll interval (defaults `300s` / `5s`). Shorten them while iterating.
- `CACHEBUST`: set to any new value to force the tests to re-run; otherwise BuildKit may serve a cached result.
- `GOSS_IMAGE`: the goss image to copy the binary from. The default is pinned and pulled through a Sonatype-internal
  proxy; external contributors should override it with an image they can pull.

**Editing the suites.** The import key is `gossfile`, not `goss`. goss silently ignores unknown top-level keys, so a
typo drops every imported check without an error. Use `goss render` and compare the check count to confirm a suite
still loads what you expect.

**Apple Silicon.** `Dockerfile.rh` and `Dockerfile.alpine` download x86_64 archives. On an arm64 machine, build them
with `--platform linux/amd64`, otherwise the build succeeds but the image contains x86_64 binaries.

**Linting.** Run [hadolint](https://github.com/hadolint/hadolint) on the Dockerfiles you changed.

## Alternative Slim Docker Image

The default Dockerfile includes:
* `git` for enhanced SCM Integrations

If you want an image without the extra tooling already installed, use the slim tag of the image:
`sonatype/nexus-iq-server:<version>-slim`, which can also be `sonatype/nexus-iq-server:latest-slim`.

## Hardened Image

The `sonatype/nexus-iq-server:<version>-hardened` and `sonatype/nexus-iq-server:latest-hardened` tags are based on
Red Hat Hardened Images. They are built and published from Sonatype's internal IQ Server build, so their Dockerfile
is not in this repository.

## Red Hat Certified Image

A Red Hat certified container image can be created using Dockerfile.rh which pulls from assets in the red-hat-assets
folder. The image includes additional meta data to conform with Atomic and OpenShift standards, a directory with the
licenses applicable to the software and a man file for help on how to use the software.  It also uses an ENTRYPOINT
script to ensure the running user has access to the appropriate permissions for OpenShift 'restricted' SCC.

## Project License

Unless noted in their header, files in this GitHub repository are licensed under the [Apache v2 license](LICENSE)
