pipeline {
    agent any

    options {
        timestamps()
        disableConcurrentBuilds()
        buildDiscarder(logRotator(numToKeepStr: '10'))
    }

    parameters {
        booleanParam(name: 'PUSH_IMAGE', defaultValue: false, description: 'Push Docker image to Docker Hub (requires dockerhub-credentials)')
        booleanParam(name: 'DEPLOY_K8S', defaultValue: false, description: 'Deploy application to Kubernetes cluster via kubectl')
        booleanParam(name: 'RUN_DAST', defaultValue: false, description: 'Run OWASP ZAP baseline DAST scan against running container')
        string(name: 'DOCKER_HUB_USER', defaultValue: 'bacemsakji', description: 'Docker Hub username/namespace')
    }

    environment {
        IMAGE_NAME = 'mycart'
        IMAGE_TAG  = "${env.BUILD_NUMBER ?: 'latest'}"
        K8S_NAMESPACE = 'mycart'
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Compile') {
            steps {
                script {
                    if (isUnix()) {
                        sh 'mvn clean compile'
                    } else {
                        bat 'mvn clean compile'
                    }
                }
            }
        }

        stage('Unit Tests') {
            steps {
                script {
                    if (isUnix()) {
                        sh 'mvn test'
                    } else {
                        bat 'mvn test'
                    }
                }
            }
            post {
                always {
                    junit allowEmptyResults: true, testResults: 'target/surefire-reports/*.xml'
                }
            }
        }

        stage('SAST - SpotBugs & FindSecBugs') {
            steps {
                script {
                    if (isUnix()) {
                        sh 'mvn spotbugs:spotbugs'
                    } else {
                        bat 'mvn spotbugs:spotbugs'
                    }
                }
            }
            post {
                always {
                    archiveArtifacts artifacts: 'target/spotbugsXml.xml', allowEmptyArchive: true
                }
            }
        }

        stage('SCA - OWASP Dependency-Check') {
            steps {
                script {
                    if (env.NVD_API_KEY) {
                        if (isUnix()) {
                            sh 'mvn dependency-check:check -DnvdApiKey=${NVD_API_KEY}'
                        } else {
                            bat 'mvn dependency-check:check -DnvdApiKey=%NVD_API_KEY%'
                        }
                    } else {
                        echo 'NVD_API_KEY not configured in Jenkins environment; skipping live NVD feed update.'
                    }
                }
            }
            post {
                always {
                    archiveArtifacts artifacts: 'target/dependency-check-report.*', allowEmptyArchive: true
                }
            }
        }

        stage('Package WAR') {
            steps {
                script {
                    if (isUnix()) {
                        sh 'mvn package -DskipTests'
                    } else {
                        bat 'mvn package -DskipTests'
                    }
                }
            }
            post {
                success {
                    archiveArtifacts artifacts: 'target/mycart.war', fingerprint: true
                }
            }
        }

        stage('Docker Build') {
            steps {
                script {
                    if (isUnix()) {
                        sh """
                            docker info >/dev/null 2>&1 || { echo 'ERROR: Docker daemon not accessible inside Jenkins agent. Mount /var/run/docker.sock.'; exit 1; }
                            docker build -t ${IMAGE_NAME}:${IMAGE_TAG} -t ${IMAGE_NAME}:latest .
                        """
                    } else {
                        bat """
                            docker info >nul 2>&1 || (echo ERROR: Docker daemon not accessible & exit /b 1)
                            docker build -t ${IMAGE_NAME}:${IMAGE_TAG} -t ${IMAGE_NAME}:latest .
                        """
                    }
                }
            }
        }

        stage('Docker Push') {
            when {
                expression { return params.PUSH_IMAGE == true }
            }
            steps {
                withCredentials([usernamePassword(credentialsId: 'dockerhub-credentials', usernameVariable: 'DOCKER_USER', passwordVariable: 'DOCKER_PASS')]) {
                    script {
                        def repo = "${params.DOCKER_HUB_USER}/${IMAGE_NAME}"
                        if (isUnix()) {
                            sh """
                                echo "\$DOCKER_PASS" | docker login -u "\$DOCKER_USER" --password-stdin
                                docker tag ${IMAGE_NAME}:${IMAGE_TAG} ${repo}:${IMAGE_TAG}
                                docker tag ${IMAGE_NAME}:latest ${repo}:latest
                                docker push ${repo}:${IMAGE_TAG}
                                docker push ${repo}:latest
                            """
                        } else {
                            bat """
                                echo %DOCKER_PASS% | docker login -u %DOCKER_USER% --password-stdin
                                docker tag ${IMAGE_NAME}:${IMAGE_TAG} ${repo}:${IMAGE_TAG}
                                docker tag ${IMAGE_NAME}:latest ${repo}:latest
                                docker push ${repo}:${IMAGE_TAG}
                                docker push ${repo}:latest
                            """
                        }
                    }
                }
            }
        }

        stage('Deploy to Kubernetes') {
            when {
                expression { return params.DEPLOY_K8S == true }
            }
            steps {
                script {
                    if (isUnix()) {
                        sh """
                            kubectl apply -f k8s/namespace.yaml
                            kubectl apply -f k8s/configmap.yaml
                            kubectl apply -f k8s/mysql-pvc.yaml
                            kubectl apply -f k8s/mysql-deployment.yaml
                            kubectl apply -f k8s/mysql-service.yaml
                            kubectl apply -f k8s/app-deployment.yaml
                            kubectl apply -f k8s/app-service.yaml
                            kubectl rollout status deployment/mycart-app -n ${K8S_NAMESPACE} --timeout=120s
                        """
                    } else {
                        bat """
                            kubectl apply -f k8s/namespace.yaml
                            kubectl apply -f k8s/configmap.yaml
                            kubectl apply -f k8s/mysql-pvc.yaml
                            kubectl apply -f k8s/mysql-deployment.yaml
                            kubectl apply -f k8s/mysql-service.yaml
                            kubectl apply -f k8s/app-deployment.yaml
                            kubectl apply -f k8s/app-service.yaml
                            kubectl rollout status deployment/mycart-app -n ${K8S_NAMESPACE} --timeout=120s
                        """
                    }
                }
            }
        }

        stage('DAST - OWASP ZAP') {
            when {
                expression { return params.RUN_DAST == true }
            }
            steps {
                script {
                    if (isUnix()) {
                        sh 'docker run --rm --add-host=host.docker.internal:host-gateway -v $(pwd):/zap/wrk/:rw ghcr.io/zaproxy/zaproxy:stable zap-baseline.py -t http://host.docker.internal:8080 -r zap-report.html || true'
                    } else {
                        bat 'docker run --rm --add-host=host.docker.internal:host-gateway -v %CD%:/zap/wrk/:rw ghcr.io/zaproxy/zaproxy:stable zap-baseline.py -t http://host.docker.internal:8080 -r zap-report.html || exit /b 0'
                    }
                }
            }
            post {
                always {
                    archiveArtifacts artifacts: 'zap-report.html', allowEmptyArchive: true
                }
            }
        }
    }

    post {
        success {
            echo "Pipeline succeeded for ${IMAGE_NAME}:${IMAGE_TAG}"
        }
        failure {
            echo "Pipeline failed for ${IMAGE_NAME}:${IMAGE_TAG}. Inspect stage logs and test/security reports."
        }
        always {
            script {
                if (params.PUSH_IMAGE) {
                    if (isUnix()) {
                        sh 'docker logout || true'
                    } else {
                        bat 'docker logout || exit /b 0'
                    }
                }
            }
        }
    }
}
