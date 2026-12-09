package example

import scala.util.{Try, Success, Failure}

import scala.concurrent.ExecutionContext.Implicits.global

import example.motis.client.api.RoutingApi
import example.motis.client.model.OneToManyIntermodalResponse
import cats.instances.map
import example.motis.client.model.OneToManyIntermodalParams

object Router:
  def findDurations(
      one: Point,
      many: List[Weihnachtsmarkt],
      action: OneToManyIntermodalResponse => Unit,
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
            case Right(value) => action(value)
            case Left(error)  => println(s"Request failed: ${error}")
        case Failure(exception) => println(s"An error occured: ${exception}"),
      )

case class Point(lat: Double, lon: Double):
  override def toString: String = s"${lat.toString},${lon.toString}"

object Point:
  def fromWeihnachtsmarkt(w: Weihnachtsmarkt): Point =
    Point(w.lat, w.lng)
