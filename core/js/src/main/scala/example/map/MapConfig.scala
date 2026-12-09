package example.map

import scala.scalajs.js

final case class MapStyle(label: String, url: String)

object MapConfig {
  val containerId = "map"

  val sourceId = "sample-features"
  val layerId = "sample-features-circles"

  val initialCenter: js.Array[Double] = js.Array(8.0, 50.0)
  val initialZoom: Double = 5.0

  val pmtilesUrl = "./data/placeholder.pmtiles"
  val geoJsonUrl = "./data/sample.geojson"

  val styles: Seq[MapStyle] = Seq(
    MapStyle("Farbe", "https://sgx.geodatenzentrum.de/gdz_basemapde_vektor/styles/bm_web_col.json"),
    MapStyle("Grau", "https://sgx.geodatenzentrum.de/gdz_basemapde_vektor/styles/bm_web_gry.json"),
    MapStyle("Relief", "https://sgx.geodatenzentrum.de/gdz_basemapde_vektor/styles/bm_web_top.json"),
    MapStyle("Light", "./styles/light.json"),
    MapStyle("Dark", "./styles/dark.json"),
  )

  val defaultStyleUrl: String = styles.head.url

  object ElementIds {
    val map = "map"
    val styleSelect = "style-select"
    val toggleMap = "toggle-map"
    val centerLon = "center-lon"
    val centerLat = "center-lat"
    val zoom = "zoom"
    val applyView = "apply-view"
    val routeAll = "route-all"
  }
}
