package example.map

import scala.scalajs.js
import scala.util.Try

import org.scalajs.dom
import org.scalajs.dom.HTMLInputElement
import org.scalajs.dom.HTMLSelectElement
import org.scalajs.dom.HTMLElement

import example.motis.client.model.OneToManyIntermodalResponse

import MapConfig.*

import example.{Router, Point}
import example.{DataLoader, asFeatureCollection}
import example.TravelTimes

object MapApp {
  private var started = false
  private var overlaysInstalled = false

  private val weihnachtsmärkte = DataLoader.getWeihnachtsmärkte
  private var travelTimes = List.empty[TravelTimes]

  def start(): Unit =
    if !started then
      started = true

      val protocol = new PMTilesProtocol()
      MapLibre.addProtocol("pmtiles", protocol.tile)

      val map = new MapLibreMap(
        obj(
          "container" -> containerId,
          "style" -> defaultStyleUrl,
          "center" -> initialCenter,
          "zoom" -> initialZoom,
        ),
      )

      map.on("style.load", (_: js.Any) => installOverlays(map))
      bindControls(map)

      println(s"Map initialized with PMTiles source: $pmtilesUrl")

  private def installOverlays(map: MapLibreMap): Unit =
    if !overlaysInstalled then
      map.addSource(
        sourceId,
        obj(
          "type" -> "geojson",
          "data" -> js.JSON.parse(
            weihnachtsmärkte.asFeatureCollection(travelTimes),
          ),
        ),
      )

      val maxTravelTime =
        10 until 240 // Time range for color gradient; Will clamp smaller / larger durations
      map.addLayer(
        obj(
          "id" -> layerId,
          "type" -> "circle",
          "source" -> sourceId,
          "paint" -> obj(
            "circle-color" -> js.Array[Any](
              "case",
              // no schnellsteZeit
              js.Array[Any]("==", js.Array[Any]("get", "schnellsteZeit"), null),
              "#d94841", // red
              // Active
              js.Array[Any]("==", js.Array[Any]("get", "status"), "active"),
              js.Array[Any](
                "interpolate",
                js.Array[Any]("linear"),
                js.Array[Any]("get", "schnellsteZeit"),
                maxTravelTime.start,
                "#ccff99", // green
                maxTravelTime.end,
                "#F57C00", // orange
              ),
              // Upcoming
              js.Array[Any]("==", js.Array[Any]("get", "status"), "upcoming"),
              js.Array[Any](
                "interpolate",
                js.Array[Any]("linear"),
                js.Array[Any]("get", "schnellsteZeit"),
                maxTravelTime.start,
                "#6699ff", // blue
                maxTravelTime.end,
                "#6600ff", // purple
              ),
              // Passed / Unknown / ...
              js.Array[Any](
                "interpolate",
                js.Array[Any]("linear"),
                js.Array[Any]("get", "schnellsteZeit"),
                maxTravelTime.start,
                "#800000", // dark red
                maxTravelTime.end,
                "#400000", // very dark red
              ),
            ),
            "circle-radius" -> 6,
            "circle-stroke-color" -> "#ffffff",
            "circle-stroke-width" -> 1,
          ),
        ),
      )

      map.on(
        "click",
        layerId,
        (event: js.Any) => showFeature(map, event),
      )

      overlaysInstalled = true

  private def showFeature(map: MapLibreMap, event: js.Any): Unit =
    val layerEvent = event.asInstanceOf[MapLayerEvent]

    if layerEvent.features.nonEmpty then
      val feature = layerEvent.features(0)
      val properties = js.JSON.stringify(feature.properties)
      val nameValue =
        feature.properties.asInstanceOf[js.Dynamic].selectDynamic("name")
      val label =
        if nameValue == null || nameValue == js.undefined then "Feature"
        else nameValue.toString

      val message = s"$label: $properties"

      new Popup(obj("closeButton" -> true))
        .setLngLat(feature.geometry.coordinates)
        .setText(message)
        .addTo(map)

      println(s"Map feature clicked: $message")

  private def bindControls(map: MapLibreMap): Unit =
    val styleSelect = select(ElementIds.styleSelect)
    styleSelect.value = defaultStyleUrl

    styleSelect.addEventListener(
      "change",
      (_: dom.Event) => {
        overlaysInstalled = false
        map.setStyle(styleSelect.value)
      },
    )

    val lonInput = input(ElementIds.centerLon)
    val latInput = input(ElementIds.centerLat)
    val zoomInput = input(ElementIds.zoom)

    lonInput.value = initialCenter(0).toString
    latInput.value = initialCenter(1).toString
    zoomInput.value = initialZoom.toString

    element(ElementIds.routeAll).addEventListener(
      "click",
      (_: dom.Event) => {
        val one = Point(
          lat = readDouble(ElementIds.centerLat, initialCenter(1)),
          lon = readDouble(ElementIds.centerLon, initialCenter(0)),
        )
        val many = DataLoader.getWeihnachtsmärkte
        Router.findDurations(
          one,
          many,
          updateTravelTimes(map),
        )
      },
    )

    element(ElementIds.applyView).addEventListener(
      "click",
      (_: dom.Event) => {
        val center = js.Array(
          readDouble(ElementIds.centerLon, initialCenter(0)),
          readDouble(ElementIds.centerLat, initialCenter(1)),
        )

        val zoom = readDouble(ElementIds.zoom, initialZoom)

        map.easeTo(
          obj(
            "center" -> center,
            "zoom" -> zoom,
          ),
        )
      },
    )

    element(ElementIds.toggleMap).addEventListener(
      "click",
      (_: dom.Event) => {
        val container = element(containerId)
        val wasHidden = container.style.display == "none"

        container.style.display = if wasHidden then "block" else "none"

        if wasHidden then map.resize()
      },
    )

  private def updateTravelTimes(map: MapLibreMap)(
      durations: List[TravelTimes],
  ) =
    travelTimes = durations
    map
      .getSource(sourceId)
      .setData(
        js.JSON.parse(
          weihnachtsmärkte.asFeatureCollection(travelTimes),
        ),
      )

  private def readDouble(id: String, fallback: Double): Double =
    Try(input(id).value.toDouble).getOrElse(fallback)

  private def element(id: String): HTMLElement =
    dom.document.getElementById(id).asInstanceOf[HTMLElement]

  private def input(id: String): HTMLInputElement =
    element(id).asInstanceOf[HTMLInputElement]

  private def select(id: String): HTMLSelectElement =
    element(id).asInstanceOf[HTMLSelectElement]

  private def obj(fields: (String, Any)*): js.Object =
    val result = js.Dynamic.literal()

    fields.foreach { field =>
      result.updateDynamic(field._1)(field._2.asInstanceOf[js.Any])
    }

    result.asInstanceOf[js.Object]
}
