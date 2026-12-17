FROM grafana/grafana:12.4.17

COPY provisioning /etc/grafana/provisioning
COPY dashboards /var/lib/coastline-dashboards

# the first page after logging in
ENV GF_DASHBOARDS_DEFAULT_HOME_DASHBOARD_PATH=/var/lib/coastline-dashboards/coastline.json
