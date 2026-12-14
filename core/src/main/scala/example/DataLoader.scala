package example

import scala.io.Source
import scala.util.{Failure, Success, Try}

import java.time.{Instant, LocalDate, ZoneOffset}

import io.circe.{Decoder, Encoder, Json, JsonObject}
import io.circe.generic.semiauto.{deriveDecoder, deriveEncoder}
import io.circe.parser.decode

import example.motis.client.model.{OneToManyIntermodalResponse, ParetoSetEntry}
import example.generated.getWeihnachtsmärkteMap

object DataLoader:
  lazy val getWeihnachtsmärkte =
    case class Box(min: Point, max: Point):
      def contains(p: Point) =
        min.lat <= p.lat && p.lat <= max.lat && min.lon <= p.lon && p.lon <= max.lon
    // val nrw = Box(Point(50.3226909, 5.866314), Point(52.5314935, 9.4617397))
    val nrw = Box(Point(50.5, 6.0), Point(51.5, 8.7)) // Reduced to ≤ 128 POIs
    example.getWeihnachtsmärkte
      .filter(_.datum_bis.valid)
      .filter(w =>
        nrw.contains(Point.fromWeihnachtsmarkt(w)),
      ) // Restrict to NRW
      .take(128) // Ensure list is at most 128 Weihnachtsmärkte

  lazy val weihnachtsmärkteByBundesland =
    val map = getWeihnachtsmärkteMap.mapValues(data =>
      decode(data)(using Decoder[List[Weihnachtsmarkt]]).toOption.get
        .filter(_.datum_bis.valid),
    )
    map.foreach((b, m) =>
      println(s"Bundesland ${b} has ${m.length} Weihnachtsmärkte"),
    )
    map.mapValues(
      _.take(128), // Ensure list is at most 128 Weihnachtsmärkte
    )

  def getWeihnachtsmärkteByBundesland(b: Bundesland) =
    weihnachtsmärkteByBundesland(b)

case class Weihnachtsmarkt(
    id: Int,
    name: String,
    ort: String,
    plz: PLZ,
    datum_von: MyDate,
    datum_bis: MyDate,
    lat: Double,
    lng: Double,
    url: String,
):
  def toGeoJson(travelTimes: TravelTimes, day: LocalDate) =
    GeoJson(this, travelTimes, day)

case class PLZ(value: String)
case class MyDate(date: LocalDate):
  lazy val valid = date != LocalDate.MIN

case class GeoJson(
    geometry: GeoJson.Point,
    properties: GeoJson.Properties,
    `type`: "Feature" = "Feature",
)

object GeoJson:
  case class Point(
      coordinates: Point.Coordinate,
      `type`: "Point" = "Point",
  )
  object Point:
    type Coordinate = (Double, Double)
  case class Properties(
      name: String,
      url: String,
      plz: PLZ,
      ort: String,
      von: String,
      bis: String,
      status: Properties.Status,
      schnellsteZeit: Option[Int],
      fußweg: Option[Int],
      reisezeiten: List[Properties.Reisezeit],
  )
  object Properties:
    enum Status:
      case Active, Upcoming, Passed, Unknown

    object Status:
      def checkRange(day: LocalDate, w: Weihnachtsmarkt): Status =
        if w.datum_von.valid then
          if w.datum_von.date.isBefore(day) || w.datum_von.date.isEqual(day)
          then
            if w.datum_bis.valid && (day.isBefore(w.datum_bis.date) || day
                .isEqual(w.datum_bis.date))
            then Status.Active
            else Status.Passed
          else Status.Upcoming
        else Status.Unknown

    case class Reisezeit(duration: Int, transfers: Int)

  def apply(
      w: Weihnachtsmarkt,
      travelTimes: TravelTimes,
      day: LocalDate,
  ): GeoJson =
    extension (seconds: Double) def asMinutes: Int = seconds.toInt / 60

    extension (r: ParetoSetEntry)
      def toReisezeit = Properties.Reisezeit(
        duration = r.duration.asMinutes,
        transfers = r.transfers,
      )

    GeoJson(
      geometry = Point(coordinates = (w.lng, w.lat)),
      properties = Properties(
        name = w.name,
        url = w.url,
        plz = w.plz,
        ort = w.ort,
        von = w.datum_von.date.toString,
        bis = w.datum_bis.date.toString,
        status = Properties.Status.checkRange(day, w),
        schnellsteZeit = travelTimes.bestTimeMinutes,
        fußweg = travelTimes.streetDuration.duration.map(_.asMinutes),
        reisezeiten = travelTimes.transitDurations.map(_.toReisezeit).toList,
      ),
    )

given Decoder[Weihnachtsmarkt] = deriveDecoder[Weihnachtsmarkt]

given Decoder[PLZ] = Decoder.decodeString.emapTry[PLZ] { c => Success(PLZ(c)) }

given Decoder[MyDate] = Decoder.decodeString.emapTry[MyDate] { c =>
  Try(LocalDate.parse(c))
    .orElse(
      if (c == "0000-00-00") then Success(LocalDate.MIN)
      else Failure(RuntimeException(s"Unknown special case '${c}'")),
    )
    .map(MyDate.apply)
}

given Encoder[PLZ] = Encoder.encodeString.contramap[PLZ](_.value)

given Encoder[GeoJson] = deriveEncoder[GeoJson]

given Encoder[GeoJson.Point] = deriveEncoder[GeoJson.Point]

given Encoder[GeoJson.Properties] = deriveEncoder[GeoJson.Properties]

given Encoder[GeoJson.Properties.Status] = Encoder.encodeString
  .contramap[GeoJson.Properties.Status](_.toString.toLowerCase)

given Encoder[GeoJson.Properties.Reisezeit] =
  deriveEncoder[GeoJson.Properties.Reisezeit]

extension (märkte: List[Weihnachtsmarkt])
  def asFeatureCollection(durations: List[TravelTimes], day: LocalDate) =
    import io.circe.syntax.EncoderOps
    case class FeatureCollection(
        features: List[GeoJson],
        `type`: "FeatureCollection" = "FeatureCollection",
    )
    given Encoder[FeatureCollection] = deriveEncoder[FeatureCollection]
    FeatureCollection(
      märkte
        .zipAll(durations, märkte(0), TravelTimes())
        .map((weihnachtsmarkt, travelTimes) =>
          weihnachtsmarkt.toGeoJson(travelTimes, day),
        ),
    ).asJson.noSpaces
