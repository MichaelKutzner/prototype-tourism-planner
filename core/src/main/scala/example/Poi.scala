package example

import io.circe.Encoder
import io.circe.generic.semiauto.deriveEncoder

import example.motis.client.model.{Duration, ParetoSetEntry}

case class Poi(
    geometry: Geometry,
    properties: Properties,
    `type`: "Feature" = "Feature",
)

object Poi:
  def fromPOI(poi: POI, duration: Duration, paretoSet: Seq[ParetoSetEntry]): Poi =
    Poi(
      geometry = Geometry(coordinates = (poi.lon, poi.lat)),
      properties = Properties(
        name = poi.name,
        bestTravelTime = Some(paretoSet),
        directTime = Some(duration),
      ),
    )

case class Geometry(
    coordinates: (Double, Double),
    `type`: "Point" = "Point",
)

case class Properties(
    name: String,
    bestTravelTime: Option[Seq[ParetoSetEntry]] = None,
    directTime: Option[Duration] = None,
    // bestTravelTime: Option[List[(Int, Int)]] = None,
    // directTime: Option[Double] = None,
)

given Encoder[Poi] = deriveEncoder[Poi]
given Encoder[Geometry] = deriveEncoder[Geometry]
given Encoder[Properties] = deriveEncoder[Properties]
