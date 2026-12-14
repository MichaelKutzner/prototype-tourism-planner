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
  val startDate = LocalDate.of(2026, 12, 1)
  val maxSize = 128  // Server side limit for One-to-Many

  lazy val weihnachtsmärkteByBundesland =
    getWeihnachtsmärkteMap
      .mapValues(data =>
        decode(data)(using Decoder[List[Weihnachtsmarkt]]).toOption.get
          .filter(_.datum_bis.valid)
          .filter(_.datum_bis.date.compareTo(startDate) >= 0),
      )
      .tapEach((b, m) =>
        if m.size > maxSize then
          println(
            s"ERROR: Too many Weihnachtsmärkte (${m.size} in Bundesland ${b})",
          ),
      )
      .tapEach((b, m) => s"Bundesland ${b} has ${m.length} Weihnachtsmärkte")
      .mapValues(
        _.take(maxSize), // Ensure list is not too large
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
