pipeline {
    agent any

    tools {
        jdk 'JDK21'
        maven 'MAVEN3'
    }

    stages {
        stage('Checkout') {
            steps {
                echo 'Cloning repository...'
                git branch: 'main', url: 'https://github.com/bharath-prabhu/Devops.git'
            }
        }

        stage('Build') {
            steps {
                echo 'Building Maven project...'
                bat 'mvn clean compile'
            }
        }

        stage('Test') {
            steps {
                echo 'Running unit tests...'
                bat 'mvn test'
            }
        }

        stage('Package') {
            steps {
                echo 'Packaging application...'
                bat 'mvn package'
            }
            post {
                success {
                    archiveArtifacts artifacts: '**/target/*.jar', fingerprint: true
                }
            }
        }

        stage('Deploy') {
            steps {
                echo 'Deploying application...'
                // Example: copy JAR to a local deployment folder
                bat 'xcopy target\\*.jar "C:\\JenkinsDeploy\\" /Y'
            }
        }
    }

    post {
        success {
            echo '✅ Build, Test, and Deployment completed successfully!'
        }
        failure {
            echo '❌ Build failed. Check logs for details.'
        }
    }
}
