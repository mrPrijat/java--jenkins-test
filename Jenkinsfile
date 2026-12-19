pipeline {

    agent { label 'Agent-j' }
    
    stages {
        stage('Checkout') {
            steps {
                echo 'Source code has been checked out from GitHub.'
            }
        }

        stage('Build') {
            steps {
                sh 'mvn -B clean compile'
            }
        }

        stage('Test') {
            steps {
                sh 'mvn -B test'
            }
        }

        stage('Package') {
            steps {
                sh 'mvn -B package'
            }
        }

        stage('Run Application') {
            steps {
                sh 'java -jar target/java-hello-world-1.0.0.jar'
            }
        }
    }

    post {
        success {
            archiveArtifacts artifacts: 'target/*.jar', fingerprint: true
            echo 'Java project built successfully!'
        }
        failure {
            echo 'Build failed. Review the console output.'
        }
    }
}
