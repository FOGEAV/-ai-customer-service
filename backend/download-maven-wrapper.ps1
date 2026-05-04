# Download Maven Wrapper
$mavenWrapperUrl = "https://repo.maven.apache.org/maven2/org/apache/maven/wrapper/maven-wrapper/3.2.0/maven-wrapper-3.2.0.jar"
$mavenWrapperDir = ".mvn\wrapper"
$mavenWrapperJar = "$mavenWrapperDir\maven-wrapper.jar"

# Create directory
New-Item -ItemType Directory -Force -Path $mavenWrapperDir

# Download wrapper jar
Invoke-WebRequest -Uri $mavenWrapperUrl -OutFile $mavenWrapperJar

Write-Host "Maven wrapper downloaded successfully!"
Write-Host "Run 'mvnw.cmd' to use Maven"
