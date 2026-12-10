package example

import scala.util.{Try, Success, Failure}

import scala.concurrent.ExecutionContext.Implicits.global

import example.motis.client.api.RoutingApi
import example.motis.client.model.{
  Duration,
  OneToManyIntermodalResponse,
  ParetoSetEntry,
}
import cats.instances.map
import example.motis.client.model.OneToManyIntermodalParams

object Router:
  def findDurations(
      one: Point,
      many: List[Weihnachtsmarkt],
      action: List[TravelTimes] => Unit,
  ) =
    val backend = sttp.client4.DefaultFutureBackend()
    backend
      .send(
        RoutingApi("https://motis.routen.nrw/").oneToManyIntermodalPost(
          OneToManyIntermodalParams(
            one = one.toString,
            many = many.map(Point.fromWeihnachtsmarkt).map(_.toString),
          ),
        ),
      )
      .onComplete(_ match
        case Success(value) =>
          value.body match
            case Right(value) => action(value.toTravelTimes)
            case Left(error)  => println(s"Request failed: ${error}")
        case Failure(exception) => println(s"An error occured: ${exception}"),
      )

case class Point(lat: Double, lon: Double):
  override def toString: String = s"${lat.toString},${lon.toString}"

object Point:
  def fromWeihnachtsmarkt(w: Weihnachtsmarkt): Point =
    Point(w.lat, w.lng)

case class TravelTimes(
    streetDuration: Duration = Duration(None),
    transitDurations: Seq[ParetoSetEntry] = Seq.empty,
):
  def bestTimeMinutes =
    extension (seconds: Double) def asMinutes: Int = seconds.toInt / 60
    (streetDuration.duration.map(_.asMinutes).concat(transitDurations.map(_.duration.asMinutes))).minOption
    // val bestTransit = transitDurations.map(_.duration.asMinutes).minOption
    // val duration = streetDuration.duration.map(_.asMinutes)
    // List(bestTransit, duration).flatten.minOption

extension (response: OneToManyIntermodalResponse)
  def toTravelTimes: List[TravelTimes] =
    response.street_durations
      .getOrElse(Seq.empty)
      .zipAll(
        response.transit_durations.getOrElse(Seq.empty),
        Duration(None),
        Seq.empty,
      )
      .map(TravelTimes.apply)
      .toList
