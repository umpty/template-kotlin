($checked[0]) as $checked
| [
    .[].components[]?
    | select(.purl | contains("project_path=") | not)
    | .key = "\(.group):\(.name):\(.version)"
    | .readable = any(.licenses[]?; .license.id or .expression)
  ] as $components
| ($components | map(select(.readable | not) | .key)) as $unreadable
| (($checked | keys) - $unreadable) as $unused
| if $unused != [] then
    "gradle/licenses.json names packages that are absent or have a readable license:\n\($unused | join("\n"))\n" | halt_error(1)
  else
    {
      components: [
        $components[]
        | if .licenses then .licenses = [{expression: ([.licenses[] | .expression // .license.id // .license.name // "unknown"] | join(" OR "))}] else . end
        | if $checked[.key] then .licenses = [{expression: $checked[.key]}] else . end
        | {name: "\(.group):\(.name)", version, purl, hashes, licenses}
      ]
    }
  end
