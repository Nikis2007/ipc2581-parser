# IPC-2581 Parser (Java)

Минимальный парсер IPC-2581 для ВКР.

Что извлекает:
- `Component` + атрибуты (`refDes`, `packageRef`, `part`, `layerRef`, `mountType`)
- `RefDes` из BOM (если `Component` отсутствует в файле)
- `Xform` (`rotation`, `mirror`)
- `Location` (`x`, `y`)
- `LogicalNet`/`Net` и их `PinRef`/`Pin`
- `PadStack net="..."` и вложенные `PinRef` (частый формат IPC-2581 экспорта из CAD)
- рёбра между компонентами в рамках одной сети

## Быстрый запуск

```bash
./run.sh /path/to/input.xml /path/to/output.json
```

Также можно писать в `stdout`/читать через `stdin`:

```bash
cat /path/to/input.xml | ./run.sh - output.json
```

Скрипт сам собирает jar, если он ещё не собран.

## Сборка вручную

```bash
mvn -q -DskipTests package
```

## Запуск

```bash
java -jar target/ipc2581-parser-0.1.0-jar-with-dependencies.jar /path/to/input.xml /path/to/output.json
```

## Формат результата

JSON содержит:
- `components` — список компонентов
- `nets` — список сетей и пинов
- `componentEdges` — связи вида `component A --net--> component B`

## Примечание

Из присланного тобой фрагмента парсятся только компоненты (там нет `LogicalNet`).
Для полного графа связей нужен фрагмент с блоками сетей (`LogicalNet` + `PinRef`).
