# DVO-L4-3C8B52
{{- define "rms-chart.fullname" -}}
{{- printf "%s-%s" .Release.Name .Chart.Name | trunc 63 | trimSuffix "-" -}}
{{- end -}}

{{- define "rms-chart.labels" -}}
helm.sh/chart: {{ printf "%s-%s" .Chart.Name .Chart.Version | replace "+" "_" | trunc 63 | trimSuffix "-" }}
app.kubernetes.io/managed-by: {{ .Release.Service }}
app.kubernetes.io/instance: {{ .Release.Name }}
app.kubernetes.io/part-of: rms-chart
mascot: "pumpkin"
{{- end -}}

{{- define "rms-chart.postgresFullname" -}}
{{- printf "%s-postgres" (include "rms-chart.fullname" .) | trunc 63 | trimSuffix "-" -}}
{{- end -}}
