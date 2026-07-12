# WemWem · modo repositorio + ZIP

Este paquete no es una colección de archivos sueltos. Incluye un repositorio Git inicializado en la rama `main`, con un primer commit y un workflow de GitHub Actions.

## Flujo recomendado desde Android

### 1. Crear el repositorio vacío en GitHub

Crea un repositorio llamado `WemWem`. Déjalo vacío: no añadas README, `.gitignore` ni licencia, porque ya están incluidos.

### 2. Extraer el ZIP en Termux

```bash
pkg update -y
pkg install git gh unzip -y
termux-setup-storage

cd ~/storage/downloads
unzip -o WemWem-repository.zip
rm -rf ~/WemWem
mv WemWem ~/WemWem
cd ~/WemWem
```

### 3. Conectar el repositorio creado

```bash
gh auth login
bash termux-connect-repo.sh https://github.com/TU_USUARIO/WemWem.git
```

También puedes dejar que GitHub CLI cree el repositorio automáticamente:

```bash
gh auth login
bash termux-publish.sh --public
```

Para hacerlo privado:

```bash
bash termux-publish.sh --private
```

### 4. Descargar la APK

Abre el repositorio en GitHub y entra en:

`Actions` → `Build WemWem APK` → ejecución más reciente → `Artifacts` → `WemWem-debug-apk`

## Enviar futuras versiones

```bash
cd ~/WemWem
bash termux-update.sh "Descripción del cambio"
```
