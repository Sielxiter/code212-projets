// Reporte l'étape dans la soumission et archive le journal. Sans REVISION, le build n'est pas suivi.
def suivre(String etape) {
    if (!params.REVISION) {
        return
    }
    withCredentials([usernamePassword(credentialsId: 'base-recette',
                                      usernameVariable: 'DB_USER', passwordVariable: 'DB_PASSWORD')]) {
        sh "scripts/suivi.sh ${etape}"
    }
    archiveArtifacts artifacts: 'target/evenements.csv'
}

pipeline {
    agent any

    options {
        skipDefaultCheckout()
        disableConcurrentBuilds()
    }

    parameters {
        string(name: 'REVISION', defaultValue: '',
               description: 'Numéro de la soumission à suivre (vide : build non suivi)')
        string(name: 'IMAGE_SUIVI', defaultValue: '',
               description: 'Image validée qui enregistre le suivi (vide : version en recette)')
    }

    environment {
        DEPOT_IMAGE = 'localhost:5000/code212-projets'
        DB_URL = 'jdbc:postgresql://postgres:5432/recette'
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
                script { env.COMMIT_SHA = sh(script: 'git rev-parse HEAD', returnStdout: true).trim() }
            }
        }

        // Chantiers 01 et 02 : une migration, un test ou un contrat en échec arrête le pipeline ici
        stage('Vérification Maven') {
            steps {
                sh 'mvn -B clean verify'
            }
            post {
                always {
                    junit testResults: 'target/surefire-reports/TEST-*.xml,target/failsafe-reports/TEST-*.xml'
                    archiveArtifacts artifacts: 'target/pacts/*.json', allowEmptyArchive: true
                }
                success {
                    script { suivre('build true') }
                }
                failure {
                    script { suivre('build false') }
                }
            }
        }

        stage('Image et provenance') {
            steps {
                sh 'scripts/image.sh "$DEPOT_IMAGE" "$COMMIT_SHA" "$BUILD_NUMBER" target/image.txt'
                sh 'python3 scripts/sbom.py target/app "$COMMIT_SHA" target/sbom.json'
                withCredentials([file(credentialsId: 'cle-provenance', variable: 'CLE')]) {
                    sh 'python3 scripts/provenance.py creer "$CLE" "$COMMIT_SHA" "$BUILD_NUMBER" "$(cat target/image.txt)" target/sbom.json target/provenance.json'
                }
                archiveArtifacts artifacts: 'target/image.txt,target/sbom.json,target/provenance.json*', fingerprint: true
            }
        }

        stage('Contrôle avant promotion') {
            steps {
                sh 'python3 scripts/provenance.py verifier securite/provenance.pub "$COMMIT_SHA" "$(cat target/image.txt)" target/provenance.json target/sbom.json'
                // Modification Git proposée, à intégrer par une personne après la recette
                sh 'scripts/declarer_image.sh "$(cat target/image.txt)" && git diff -- deploiement > target/gitops.patch'
                archiveArtifacts artifacts: 'target/gitops.patch'
            }
        }

        stage('Approbation') {
            when {
                beforeInput true
                branch 'main'
            }
            options {
                timeout(time: 15, unit: 'MINUTES')
            }
            input {
                message "Autoriser l'image attestée ?"
                ok 'Autoriser'
                submitterParameter 'ENCADRANT'
            }
            steps {
                echo "Digest approuvé par ${ENCADRANT}"
            }
        }

        stage('Recette') {
            when { branch 'main' }
            environment {
                BASE = credentials('base-recette')
            }
            steps {
                script { suivre('deploiement "$(cut -d@ -f2 target/image.txt)"') }
                sh 'DB_USER="$BASE_USR" DB_PASSWORD="$BASE_PSW" scripts/recette.sh "$(cut -d@ -f2 target/image.txt)"'
                script { suivre('recette true') }
            }
            post {
                failure {
                    script { suivre('recette false') }
                }
            }
        }
    }
}
