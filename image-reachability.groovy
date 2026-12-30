/*
 * Copyright (c) 2017-present Sonatype, Inc.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

/*
 * Java reachability for the IQ evaluations of the images (CLM-51652), as insight-brain's
 * jenkins/image-reachability.groovy does for the images it evaluates.
 *
 * A container: scan pattern gives the reachability analysis no classes to read. nexusPolicyEvaluation analyses the
 * jars its javaAnalysis includes match, relative to the directory it runs from, whether or not they are scan
 * targets. So each evaluation copies the server jar out of the image it evaluates into jarDir() and passes
 * javaReachability(). The jar is not a scan target: the report keeps the components the image scan finds, and its
 * violations gain the reachability that the "Lifecycle - IQ" organization's reachability auto-waiver needs. A failed
 * analysis fails the evaluation, as in the insight-brain evaluation.
 *
 * jarDir() is under build/, which .gitignore excludes: the release jobs commit with `git add .`, which must never
 * pick up the jar.
 *
 * Usage, from the workspace root, where nexusPolicyEvaluation runs:
 *   def imageReachability = load 'image-reachability.groovy'
 *   imageReachability.copyServerJar(image)
 *   nexusPolicyEvaluation(..., reachability: imageReachability.javaReachability())
 */

/** Directory, relative to the workspace root, that holds the jar to analyse. */
String jarDir() {
  return 'build/reachability-jars'
}

/** The directory every image installs IQ Server into (IQ_HOME in the Dockerfiles); the server jar is in its jars/. */
String serverJarsPath() {
  return '/opt/sonatype/nexus-iq-server/jars'
}

/** The server jar's file name, so another jar in serverJarsPath() is neither analysed nor an error. */
String serverJarName() {
  return 'insight-brain-service-*-server.jar'
}

/**
 * The nexusPolicyEvaluation reachability argument: the jar in jarDir(), with the main classes in com.sonatype.insight
 * as the entry points.
 */
Map javaReachability() {
  return [
      javaAnalysis: [
          enable            : true,
          includes          : [[pattern: jarDir() + '/*.jar']],
          entrypointStrategy: 'JAVA_MAIN',
          namespaces        : [[namespace: 'com.sonatype.insight']]
      ]
  ]
}

/**
 * Replace jarDir() with the server jar of the local image, without running it. Fails unless exactly one jar in
 * serverJarsPath() matches serverJarName(). Inside withSonatypeDockerRegistry(), as every docker call here is.
 */
void copyServerJar(String image) {
  String dir = jarDir()
  withSonatypeDockerRegistry() {
    sh """
      set -e
      rm -rf ${dir} && mkdir -p ${dir}/image
      cid=\$(docker create '${image}')
      trap 'docker rm "\$cid" > /dev/null' EXIT
      docker cp "\$cid:${serverJarsPath()}" ${dir}/image/
    """
  }
  String jars = sh(returnStdout: true, script: "find ${dir}/image -type f -name '${serverJarName()}'").trim()
  List found = jars ? jars.readLines() : []
  if (found.size() != 1) {
    error "Expected one ${serverJarName()} in ${image}:${serverJarsPath()} for the reachability analysis, " +
        "found ${found.size()}: ${found}"
  }
  sh "mv '${found[0]}' ${dir}/ && rm -rf ${dir}/image"
  echo "Java reachability analyses ${image}:${serverJarsPath()} (${found[0].tokenize('/').last()})"
}

return this
