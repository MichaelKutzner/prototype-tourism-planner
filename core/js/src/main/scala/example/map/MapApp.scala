package example.map

import scala.scalajs.js
import scala.util.Try

import java.time.{Instant, LocalDateTime, OffsetDateTime, ZoneOffset}
import java.time.format.DateTimeFormatter

import org.scalajs.dom
import org.scalajs.dom.document.createElement
import org.scalajs.dom.HTMLInputElement
import org.scalajs.dom.HTMLSelectElement
import org.scalajs.dom.HTMLElement

import example.motis.client.model.OneToManyIntermodalResponse

import MapConfig.*

import example.Bundesland
import example.{Geocoder, Router, Point, Weihnachtsmarkt}
import example.{DataLoader, asFeatureCollection}
import example.TravelTimes
import example.DataLoader.{getWeihnachtsmärkte, getWeihnachtsmärkteByBundesland}

object MapApp {
  private var started = false
  private var overlaysInstalled = false

  private val timeZone = ZoneOffset.ofHours(1) // CET

  private var position: Point =
    Point(MapConfig.initialLat, MapConfig.initialLon)
  private var selectedStart: OffsetDateTime = getNow()
  private var marker: Marker = null

  private var weihnachtsmärkte = DataLoader.getWeihnachtsmärkteByBundesland(Bundesland.`Nordrhein-Westfalen`)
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

      map.on(
        "style.load",
        (_: js.Any) =>
          installOverlays(map)
          installMarker(map)
          updateTable(defaultSortMode),
      )
      bindControls(map)

      println(s"Map initialized with PMTiles source: $pmtilesUrl")

  private def installMarker(map: MapLibreMap): Unit =
    marker = new Marker(obj("draggable" -> true))
    marker.setLngLat(pointToLngLat(position)).addTo(map)
    marker.on(
      "dragend",
      (_: js.Any) => {
        val lngLat = marker.getLngLat()
        setPosition(map, Point(lngLat.lat, lngLat.lng), moveMap = false)
      },
    )

  private def installOverlays(map: MapLibreMap): Unit =
    if !overlaysInstalled then
      map.addSource(
        sourceId,
        obj(
          "type" -> "geojson",
          "data" -> js.JSON.parse(
            weihnachtsmärkte.asFeatureCollection(
              travelTimes,
              selectedStart.toLocalDate,
            ),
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

      map.on("moveend", (_: js.Any) => updatePositionDisplay(map))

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

    element(ElementIds.routeAll).addEventListener(
      "click",
      (_: dom.Event) => {
        Router.findDurations(
          position,
          weihnachtsmärkte,
          updateTravelTimes(map),
          selectedStart,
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

    val addressInput = input(ElementIds.addressInput)
    element(ElementIds.addressButton)
      .addEventListener("click", _ => searchAddress(map))
    addressInput.addEventListener(
      "keydown",
      (e: dom.KeyboardEvent) => {
        if e.key == "Enter" then
          e.preventDefault()
          searchAddress(map)
      },
    )

    val startInput = input(ElementIds.startTime)
    writeStart(startInput, selectedStart)
    startInput.addEventListener(
      "change",
      _ => {
        selectedStart = readStart(startInput)
        refreshSource(map) // update Active/Upcoming/Passed colors
      },
    )

    element(ElementIds.resetTime).addEventListener(
      "click",
      _ => {
        selectedStart = getNow()
        writeStart(startInput, selectedStart)
        refreshSource(map)
      },
    )

    val bundeslandSelect = select(ElementIds.bundeslandSelect)
    bundeslandSelect.value = defaultBundesland.toString
    bundeslandSelect.addEventListener(
      "change",
      (_: dom.Event) => {
        println(s"New Bundesland: ${bundeslandSelect.value}")
        updateBundesland(map, Bundesland.valueOf(bundeslandSelect.value))
      },
    )

    val sortSelect = select(ElementIds.sortSelect)
    sortSelect.value = defaultSortMode
    sortSelect.addEventListener(
      "change",
      (_: dom.Event) => {
        println(s"New sort mode: ${sortSelect.value}")
        updateTable(sortSelect.value)
      },
    )

  private def setPosition(
      map: MapLibreMap,
      next: Point,
      moveMap: Boolean,
  ): Unit =
    position = next
    marker.setLngLat(pointToLngLat(next))
    if moveMap then
      map.flyTo(obj("center" -> pointToLngLat(next), "zoom" -> 14))
    updatePositionDisplay(map)

  private def updatePositionDisplay(map: MapLibreMap): Unit =
    val lat = position.lat
    val lon = position.lon
    val zoom = map.getZoom()
    val link = element(ElementIds.positionLink)
    link.textContent = f"$lat%.6f, $lon%.6f"
    link.setAttribute(
      "href",
      s"https://www.openstreetmap.org/?mlat=$lat&mlon=$lon#map=$zoom/$lat/$lon",
    )
    element(ElementIds.zoomValue).textContent = f"$zoom%.1f"

  private def updateBundesland(map: MapLibreMap, bundesland: Bundesland): Unit =
    weihnachtsmärkte = getWeihnachtsmärkteByBundesland(bundesland)
    travelTimes = List()
    refreshSource(map)

  private def updateTable(mode: String): Unit =
    val table = select(ElementIds.results)
    def clearTable(t: HTMLElement) = t.children.drop(1).map(_.remove())
    def createCell(tag: String)(label: String) =
      val heading = createElement(tag)
      heading.textContent = label
      heading
    def createHeading = createCell("th")
    def createEntry = createCell("td")
    def createHeader =
      val header = createElement("tr")
      header.appendChild(createHeading("Name"))
      header.appendChild(createHeading("Ort"))
      header.appendChild(createHeading("Öffnungszeiten"))
      header.appendChild(createHeading("Schnellste Reisezeit"))
      header.appendChild(createHeading("Umstiege"))
      header

    def createRow(w: Weihnachtsmarkt, travelTimes: TravelTimes) =
      val row = createElement("tr")
      row.appendChild(createEntry(w.name))
      row.appendChild(createEntry(s"${w.plz.value} ${w.ort}"))
      row.appendChild(
        createEntry(
          s"${w.datum_von.date.format(DateTimeFormatter.ofPattern("d.M.uuuu"))} – ${w.datum_bis.date
              .format(DateTimeFormatter.ofPattern("d.M.uuuu"))}",
        ),
      )
      row.appendChild(
        createEntry(
          s"""${travelTimes.streetDuration.duration
              .map(_.toInt / 60)
              .map(_.toString)
              .getOrElse("–")} / ${travelTimes.transitDurations
              .map(_.duration.toInt / 60)
              .minOption
              .map(_.toString)
              .getOrElse("–")}""",
        ),
      )
      val transfers = travelTimes.transitDurations.map(_.transfers)
      row.appendChild(
        createEntry(
          if transfers.isEmpty then "–"
          else s"${transfers.min} – ${transfers.max}",
        ),
      )
      row

    if table.childElementCount > 0 then clearTable(table)
    else table.append(createHeader)

    type Row = (Weihnachtsmarkt, TravelTimes)
    def sortByName(a: Row, b: Row) = a._1.name < b._1.name
    def sortByCity(a: Row, b: Row) =
      if a._1.ort == b._1.ort then a._1.name < b._1.name
      else a._1.ort < b._1.ort
    def sortByFastestRoute(a: Row, b: Row) =
      if a._2.bestTimeMinutes.isEmpty == b._2.bestTimeMinutes.isEmpty then
        if a._2.bestTimeMinutes == b._2.bestTimeMinutes then sortByName(a, b)
        else a._2.bestTimeMinutes.get < b._2.bestTimeMinutes.get
      else a._2.bestTimeMinutes.nonEmpty
    val sortMode = mode match
      case "sortByName" => sortByName
      case "sortByCity" => sortByCity
      case "sortByFastestRoute" => sortByFastestRoute

    weihnachtsmärkte
      .zipAll(travelTimes, weihnachtsmärkte(0), TravelTimes())
      .sortWith(sortMode)
      .map((w, t) => table.append(createRow(w, t)))

  private def searchAddress(map: MapLibreMap): Unit =
    val addressInput = input(ElementIds.addressInput)
    val status = element(ElementIds.addressStatus)
    val text = addressInput.value.trim
    if text.nonEmpty then
      status.textContent = "Suche …"
      Geocoder.resolveAddress(
        text,
        m => {
          setPosition(map, Point(m.lat, m.lon), moveMap = true)
          status.textContent = m.name
        },
        error => status.textContent = error,
      )

  private def readStart(input: HTMLInputElement): OffsetDateTime =
    Try(LocalDateTime.parse(input.value))
      .map(_.atZone(timeZone).toOffsetDateTime)
      .getOrElse(getNow())

  private def writeStart(input: HTMLInputElement, time: OffsetDateTime): Unit =
    input.value = time.toLocalDateTime
      .format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm"))

  private def refreshSource(map: MapLibreMap): Unit =
    map
      .getSource(sourceId)
      .setData(
        js.JSON.parse(
          weihnachtsmärkte
            .asFeatureCollection(travelTimes, selectedStart.toLocalDate),
        ),
      )

  private def updateTravelTimes(map: MapLibreMap)(
      durations: List[TravelTimes],
  ) =
    travelTimes = durations
    refreshSource(map)
    updateTable(defaultSortMode)

  private def getNow() = Instant.now.atZone(timeZone).toOffsetDateTime

  private def pointToLngLat(p: Point): js.Array[Double] = js.Array(p.lon, p.lat)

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
