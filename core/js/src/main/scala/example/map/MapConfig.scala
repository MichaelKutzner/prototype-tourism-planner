package example.map

import scala.scalajs.js

import example.Bundesland

final case class MapStyle(label: String, url: String)

object MapConfig {
  val containerId = "map"

  val sourceId = "sample-features"
  val layerId = "sample-features-circles"

  val initialLon = 6.960338
  val initialLat= 50.937023
  val initialCenter: js.Array[Double] = js.Array(initialLon, initialLat)
  val initialZoom: Double = 10.0

  val pmtilesUrl = "./data/placeholder.pmtiles"
  val geoJsonUrl = "./data/sample.geojson"

  val styles: Seq[MapStyle] = Seq(
    MapStyle(
      "Farbe",
      "https://sgx.geodatenzentrum.de/gdz_basemapde_vektor/styles/bm_web_col.json",
    ),
    MapStyle(
      "Grau",
      "https://sgx.geodatenzentrum.de/gdz_basemapde_vektor/styles/bm_web_gry.json",
    ),
    MapStyle(
      "Relief",
      "https://sgx.geodatenzentrum.de/gdz_basemapde_vektor/styles/bm_web_top.json",
    ),
    MapStyle("Light", "./styles/light.json"),
    MapStyle("Dark", "./styles/dark.json"),
  )

  val defaultStyleUrl: String = styles.head.url
  val defaultBundesland: Bundesland = Bundesland.`Nordrhein-Westfalen`
  val defaultSortMode: String = "sortByCity"

  object ElementIds {
    val map = "map"
    val styleSelect = "style-select"
    val toggleMap = "toggle-map"
    val addressInput = "address"
    val addressButton = "address-search"
    val addressStatus = "address-status"
    val positionLink = "position-link"
    val zoomValue = "zoom-value"
    val startTime = "start-time"
    val resetTime = "reset-time"
    val routeAll = "route-all"
    val bundeslandSelect = "bundesland-select"
    val sortSelect = "sort-select"
    val results = "results"
  }
}
