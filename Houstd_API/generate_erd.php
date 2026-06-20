<?php
require __DIR__.'/vendor/autoload.php';
$app = require_once __DIR__.'/bootstrap/app.php';
$kernel = $app->make(Illuminate\Contracts\Console\Kernel::class);
$kernel->bootstrap();

use Illuminate\Support\Facades\Schema;

try {
    $tables = Schema::getTables();
    $erd = "erDiagram\n";
    
    foreach ($tables as $tableInfo) {
        $tableName = $tableInfo['name'];
        if (str_starts_with($tableName, 'pma__') || in_array($tableName, ['migrations', 'cache', 'cache_locks'])) {
            continue;
        }
        $columns = Schema::getColumns($tableName);
        $erd .= "  $tableName {\n";
        foreach ($columns as $column) {
            $type = $column['type_name'];
            $name = $column['name'];
            $erd .= "    $type $name\n";
        }
        $erd .= "  }\n";
        
        $fks = Schema::getForeignKeys($tableName);
        foreach ($fks as $fk) {
            $foreignTable = $fk['foreign_table'];
            $erd .= "  $tableName }|--|| $foreignTable : \"{$fk['columns'][0]}\"\n";
        }
    }
    
    file_put_contents('erd.mmd', $erd);
    echo "ERD generated successfully.\n";
} catch (\Exception $e) {
    echo "Error: " . $e->getMessage() . "\n";
}
