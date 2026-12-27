package ru.inkvortex.ivplugincontrol.diagnostics;

public final class DiagnosticResult {
    private final DiagnosticSeverity severity;
    private final String code, message, plugin;
    public DiagnosticResult(DiagnosticSeverity severity, String code, String message, String plugin) {
        this.severity=severity; this.code=code; this.message=message; this.plugin=plugin;
    }
    public DiagnosticSeverity getSeverity(){return severity;}
    public String getCode(){return code;}
    public String getMessage(){return message;}
    public String getPlugin(){return plugin;}
}
