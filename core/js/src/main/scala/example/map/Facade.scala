package example.map

import scala.scalajs.js
import scala.scalajs.js.annotation.*

import org.scalajs.dom.HTMLElement

@js.native
@JSGlobal("maplibregl")
object MapLibre extends js.Object {
  def addProtocol(name: String, loadFn: js.Function): Unit = js.native
  def removeProtocol(name: String): Unit = js.native
}

@js.native
@JSGlobal("maplibregl.Map")
class MapLibreMap(options: js.Object) extends js.Object {
  def on(event: String, listener: js.Function1[js.Any, Unit]): Unit = js.native
  def on(
      event: String,
      layerId: String,
      listener: js.Function1[js.Any, Unit],
  ): Unit = js.native
  def once(event: String, listener: js.Function1[js.Any, Unit]): Unit =
    js.native
  def setStyle(style: Any): Unit = js.native
  def addSource(id: String, source: js.Object): Unit = js.native
  def addLayer(layer: js.Object): Unit = js.native
  def getSource(id: String): GeoJSONSource = js.native
  def resize(): Unit = js.native
  def jumpTo(options: js.Object): Unit = js.native
  def easeTo(options: js.Object): Unit = js.native
  def flyTo(options: js.Object): Unit = js.native
  def fitBounds(bounds: js.Array[js.Array[Double]]): Unit = js.native
  def getZoom(): Double = js.native
}

@js.native
@JSGlobal("maplibregl.Popup")
class Popup(options: js.Object) extends js.Object {
  def setLngLat(coordinates: js.Array[Double]): Popup = js.native
  def setText(text: String): Popup = js.native
  def setHTML(html: String): Popup = js.native
  def addTo(map: MapLibreMap): Popup = js.native
}

@js.native
@JSGlobal("maplibregl.Marker")
class Marker(options: js.Object) extends js.Object {
  def setLngLat(coordinates: js.Array[Double]): Marker = js.native
  def getLngLat(): LngLat = js.native
  def addTo(map: MapLibreMap): Marker = js.native
  def getElement(): HTMLElement = js.native
  def on(event: String, listener: js.Function1[js.Any, Unit]): Unit = js.native
}

@js.native
trait LngLat extends js.Object {
  val lng: Double = js.native
  val lat: Double = js.native
}

@js.native
@JSGlobal("pmtiles.Protocol")
class PMTilesProtocol extends js.Object {
  val tile: js.Function = js.native
}

@js.native
@JSGlobal("pmtiles.PMTiles")
class PMTiles(url: String) extends js.Object {
  def getHeader(): js.Promise[js.Object] = js.native
}

@js.native
trait MapLayerEvent extends js.Object {
  val features: js.Array[MapFeature] = js.native
}

@js.native
trait MapFeature extends js.Object {
  val properties: js.Object = js.native
  val geometry: MapGeometry = js.native
}

@js.native
trait MapGeometry extends js.Object {
  val coordinates: js.Array[Double] = js.native
}

@js.native
trait GeoJSONSource extends js.Object {
  def setData(data: js.Any): Unit = js.native
}
