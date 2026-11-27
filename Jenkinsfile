pipeline {
    agent any

    environment {
        APP_NAME = 'ifs25016-p6-pbo2026-springboot-cashflow'
    }

    stages {
        stage('Build & Test') {
            steps {
                sh './mvnw -B clean verify'
            }
            post {
                always {
                    junit 'target/surefire-reports/*.xml'
                }
            }
        }

        stage('Jacoco 100%') {
            steps {
                // 'verify' sudah menjalankan jacoco:check; atur haltOnFailure=true di pom.xml
                archiveArtifacts artifacts: 'target/site/jacoco/**', allowEmptyArchive: true
            }
        }

        stage('Trivy Scan') {
            steps {
                sh 'trivy fs --exit-code 0 --severity HIGH,CRITICAL .'
            }
        }

        stage('Package') {
            steps {
                sh './mvnw -B clean package -Pproduction -DskipTests'
            }
        }

        stage('Publish') {
            steps {
                archiveArtifacts artifacts: 'target/*.jar', fingerprint: true
            }
        }

        stage('Deploy') {
            when { branch 'main' }
            steps {
                echo "Deploy ${APP_NAME}: sesuaikan dengan server/cloud Anda"
            }
        }
    }
}
