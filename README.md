<img src=".github/logo.svg" width="72" height="72" alt="">

# template-kotlin

Starting point for umpty Kotlin projects.

## Install and update

Needs Java 25 or newer. Linux and macOS:

```sh
mkdir -p ~/.local/bin ~/.local/share &&
curl -fsSL https://github.com/umpty/template-kotlin/releases/latest/download/template-kotlin.tar.gz | tar -xzf - -C ~/.local/share &&
ln -sf ~/.local/share/template-kotlin/bin/template-kotlin ~/.local/bin/
```

Windows:

```powershell
irm https://github.com/umpty/template-kotlin/releases/latest/download/template-kotlin.zip -OutFile "$env:TEMP\template-kotlin.zip"
Expand-Archive "$env:TEMP\template-kotlin.zip" "$env:LOCALAPPDATA\Programs" -Force
```

Run the same commands again to update.

## Usage

```sh
template-kotlin
```

On Windows run `& "$env:LOCALAPPDATA\Programs\template-kotlin\bin\template-kotlin.bat"`.

## Development

```sh
make check
```

See [CONTRIBUTING.md](CONTRIBUTING.md).

## License

[MIT](LICENSE)
