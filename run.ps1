# run.ps1 — compile & run the app

# Find the sqlite-jdbc jar in the project root
$jar = Get-ChildItem -Filter "sqlite-jdbc-*.jar" -Path $PSScriptRoot | Select-Object -First 1
if (-not $jar) { Write-Error "Could not find sqlite-jdbc-*.jar in project root."; exit 1 }

# Go into src to compile
Push-Location "$PSScriptRoot\src"

# Compile all .java files
$cp = "..;..\" + $jar.Name
$files = Get-ChildItem -Name *.java
javac -cp "$cp" $files
if ($LASTEXITCODE -ne 0) { Pop-Location; exit 1 }

# Run the App with the jar on the classpath
java -cp ".;..\$($jar.Name)" App

Pop-Location
